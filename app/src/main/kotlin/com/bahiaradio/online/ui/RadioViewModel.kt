package com.bahiaradio.online.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bahiaradio.online.BahiaRadioApplication
import com.bahiaradio.online.BuildConfig
import com.bahiaradio.online.alarm.RadioAlarmScheduler
import com.bahiaradio.online.data.AppUpdateInfo
import com.bahiaradio.online.data.AppUpdateManager
import com.bahiaradio.online.data.AudioProfile
import com.bahiaradio.online.data.FavoriteSong
import com.bahiaradio.online.data.HistoryTrack
import com.bahiaradio.online.data.LiveMetadata
import com.bahiaradio.online.data.ProgramReminder
import com.bahiaradio.online.data.RadioAlarmConfig
import com.bahiaradio.online.data.RadioRepository
import com.bahiaradio.online.data.RequestableTrack
import com.bahiaradio.online.data.ScheduleSlot
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.data.StreamPreference
import com.bahiaradio.online.data.StreamSource
import com.bahiaradio.online.data.UpdateCheckOutcome
import com.bahiaradio.online.data.UserPreferences
import com.bahiaradio.online.data.UserPreferencesRepository
import com.bahiaradio.online.data.WeeklySchedule
import com.bahiaradio.online.player.PlayerConnectionState
import com.bahiaradio.online.player.RadioPlayerController
import com.bahiaradio.online.player.RadioServiceBridge
import com.bahiaradio.online.player.ServiceTransportStatus
import com.bahiaradio.online.player.SleepTimerStatus
import com.bahiaradio.online.ui.components.readAppPermissionsStatus
import com.bahiaradio.online.ui.theme.DynamicBackdropColors
import com.bahiaradio.online.ui.theme.DynamicPaletteExtractor
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RadioTab(val label: String) {
    LIVE("En vivo"),
    STATION("Emisora"),
}

data class SongRequestUiState(
    val isOpen: Boolean = false,
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<RequestableTrack> = emptyList(),
    val summaryMessage: String? = null,
    val requestingTrackId: String? = null,
    val requestedTrackIds: Set<String> = emptySet(),
    val feedbackMessage: String? = null,
    val feedbackIsError: Boolean = false,
)

data class AppUpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val isChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val isDialogVisible: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApkFile: File? = null,
    val settingsStatusMessage: String? = null,
    val dialogError: String? = null,
    val needsInstallPermission: Boolean = false,
)

data class StationCatalogUiState(
    val history: List<HistoryTrack> = emptyList(),
    val isHistoryLoading: Boolean = true,
    val historyError: String? = null,
    val schedule: WeeklySchedule = WeeklySchedule(),
    val isScheduleLoading: Boolean = true,
    val scheduleError: String? = null,
    val isRefreshing: Boolean = false,
)

data class RadioUiState(
    val selectedTab: RadioTab = RadioTab.LIVE,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isConnected: Boolean = false,
    val activeStream: StreamSource = StreamSource.DIRECT,
    val audioSessionId: Int = 0,
    val statusNotice: String? = null,
    val metadata: LiveMetadata = LiveMetadata(),
    val sleepTimer: SleepTimerStatus = SleepTimerStatus(),
    val radioAlarm: RadioAlarmConfig = RadioAlarmConfig(),
    val catalog: StationCatalogUiState = StationCatalogUiState(),
    val favorites: List<FavoriteSong> = emptyList(),
    val programReminders: List<ProgramReminder> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val dynamicColors: DynamicBackdropColors = DynamicBackdropColors(),
    val cacheSizeLabel: String = "Calculando…",
    val cacheStatusMessage: String? = null,
    val whatIsPlayingAnnouncement: String? = null,
    val announcementSeq: Int = 0,
    val isSettingsOpen: Boolean = false,
    val isSleepTimerOpen: Boolean = false,
    val isRadioAlarmOpen: Boolean = false,
    val isPermissionsDialogOpen: Boolean = false,
    val isAboutOpen: Boolean = false,
    val songRequest: SongRequestUiState = SongRequestUiState(),
    val appUpdate: AppUpdateUiState = AppUpdateUiState(),
) {
    val isCurrentTrackFavorite: Boolean
        get() {
            val current = metadata.currentTrack ?: return false
            val key = FavoriteSong.keyFor(current.title, current.artist)
            return favorites.any { it.key == key }
        }
}

class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = UserPreferencesRepository(application)
    private val playerController = RadioPlayerController(application, viewModelScope)

    private val selectedTab = MutableStateFlow(RadioTab.LIVE)
    private val isSettingsOpen = MutableStateFlow(false)
    private val isSleepTimerOpen = MutableStateFlow(false)
    private val isRadioAlarmOpen = MutableStateFlow(false)
    private val isPermissionsDialogOpen = MutableStateFlow(false)
    private val isAboutOpen = MutableStateFlow(false)
    private val songRequestState = MutableStateFlow(SongRequestUiState())
    private val appUpdateState = MutableStateFlow(AppUpdateUiState())
    private val stationCatalogState = MutableStateFlow(StationCatalogUiState())
    private val dynamicColors = MutableStateFlow(DynamicBackdropColors())
    private val cacheUiState = MutableStateFlow(CacheUiBundle())
    private val announcementState = MutableStateFlow(AnnouncementBundle())

    private var songSearchJob: Job? = null
    private var announcementClearJob: Job? = null
    private var historyPollingJob: Job? = null

    private val sheetFlagsFlow = combine(
        combine(
            selectedTab,
            isSettingsOpen,
            isSleepTimerOpen,
            isRadioAlarmOpen,
        ) { tab, settings, sleepOpen, alarmOpen ->
            SheetPrimaryFlags(tab, settings, sleepOpen, alarmOpen)
        },
        combine(
            isPermissionsDialogOpen,
            isAboutOpen,
            songRequestState,
        ) { permsOpen, aboutOpen, reqState ->
            SheetSecondaryFlags(permsOpen, aboutOpen, reqState)
        },
    ) { primary, secondary ->
        ModalUiBundle(
            tab = primary.tab,
            settingsOpen = primary.settingsOpen,
            sleepTimerOpen = primary.sleepTimerOpen,
            radioAlarmOpen = primary.radioAlarmOpen,
            permissionsOpen = secondary.permissionsOpen,
            aboutOpen = secondary.aboutOpen,
            songRequest = secondary.songRequest,
        )
    }

    private val userLibraryFlow = combine(
        stationCatalogState,
        prefsRepo.favoritesFlow,
        prefsRepo.radioAlarmFlow,
        prefsRepo.programRemindersFlow,
        RadioServiceBridge.sleepTimerStatus,
    ) { catalog, favs, alarm, reminders, sleepStatus ->
        UserLibraryBundle(catalog, favs, alarm, reminders, sleepStatus)
    }

    private val extrasFlow = combine(
        dynamicColors,
        cacheUiState,
        announcementState,
        appUpdateState,
    ) { colors, cacheUi, announce, updState ->
        ExtrasUiBundle(colors, cacheUi, announce, updState)
    }

    val uiState: StateFlow<RadioUiState> = combine(
        combine(
            playerController.state,
            RadioServiceBridge.transportStatus,
            RadioServiceBridge.liveMetadata,
        ) { player, transport, metadata ->
            Triple(player, transport, metadata)
        },
        prefsRepo.preferencesFlow,
        sheetFlagsFlow,
        userLibraryFlow,
        extrasFlow,
    ) { (player, transport, metadata): Triple<PlayerConnectionState, ServiceTransportStatus, LiveMetadata>,
        prefs: UserPreferences,
        modals: ModalUiBundle,
        library: UserLibraryBundle,
        extras: ExtrasUiBundle ->

        RadioUiState(
            selectedTab = modals.tab,
            isPlaying = player.isPlaying,
            isBuffering = player.isBuffering || transport.isReconnecting,
            isConnected = player.isConnected,
            activeStream = transport.activeStream,
            audioSessionId = transport.audioSessionId,
            statusNotice = transport.statusNotice,
            metadata = metadata,
            sleepTimer = library.sleepTimer,
            radioAlarm = library.radioAlarm,
            catalog = library.catalog,
            favorites = library.favorites,
            programReminders = library.programReminders,
            preferences = prefs,
            dynamicColors = if (prefs.liquidGlassEnabled) extras.colors else DynamicBackdropColors(),
            cacheSizeLabel = extras.cacheUi.sizeLabel,
            cacheStatusMessage = extras.cacheUi.statusMessage,
            whatIsPlayingAnnouncement = extras.announcement.message,
            announcementSeq = extras.announcement.sequence,
            isSettingsOpen = modals.settingsOpen,
            isSleepTimerOpen = modals.sleepTimerOpen,
            isRadioAlarmOpen = modals.radioAlarmOpen,
            isPermissionsDialogOpen = modals.permissionsOpen,
            isAboutOpen = modals.aboutOpen,
            songRequest = modals.songRequest,
            appUpdate = extras.appUpdate,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RadioUiState(),
    )

    init {
        viewModelScope.launch {
            val initialPrefs = prefsRepo.preferencesFlow.first()
            playerController.connect(autoPlayIfRequested = initialPrefs.autoPlayOnStart)

            // Show clean first-launch permissions assistant once if any recommended permission is pending
            if (!initialPrefs.onboardingCompleted) {
                val permStatus = readAppPermissionsStatus(getApplication())
                if (permStatus.allGranted) {
                    prefsRepo.setOnboardingCompleted(true)
                } else {
                    isPermissionsDialogOpen.value = true
                }
            }
        }

        // Hydrate history & weekly schedule from persistent local cache immediately for instant UI
        viewModelScope.launch {
            val cachedHistory = RadioRepository.loadCachedHistory()
            val cachedSchedule = RadioRepository.loadCachedSchedule()
            stationCatalogState.update { current ->
                current.copy(
                    history = if (cachedHistory.isNotEmpty()) cachedHistory else current.history,
                    isHistoryLoading = cachedHistory.isEmpty(),
                    schedule = cachedSchedule ?: current.schedule,
                    isScheduleLoading = cachedSchedule == null,
                )
            }
            refreshHistory(silent = cachedHistory.isNotEmpty())
            refreshSchedule(silent = cachedSchedule != null)
        }

        // Fast first-frame metadata fetch if service hasn't populated yet
        viewModelScope.launch {
            if (RadioServiceBridge.liveMetadata.value.currentTrack == null) {
                RadioRepository.fetchNowPlaying()?.let { metadata ->
                    RadioServiceBridge.updateMetadata(metadata)
                    metadata.currentTrack?.let { track ->
                        if (metadata.artworkUrl == null) {
                            val art = RadioRepository.resolveArtworkUrl(track)
                            if (!art.isNullOrBlank()) {
                                val latest = RadioServiceBridge.liveMetadata.value
                                if (latest.currentTrack?.raw == track.raw) {
                                    RadioServiceBridge.updateMetadata(latest.copy(artworkUrl = art))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Silent background check for a newer GitHub Release after initial launch settles
        viewModelScope.launch {
            delay(2_800L)
            checkForUpdates(manual = false)
        }

        viewModelScope.launch {
            RadioServiceBridge.liveMetadata
                .map { it.artworkUrl }
                .distinctUntilChanged()
                .collect { url ->
                    dynamicColors.value = DynamicPaletteExtractor.extractFromUrl(
                        context = getApplication(),
                        artworkUrl = url,
                    )
                }
        }

        refreshCacheSize()
    }

    fun onUiForegroundChanged(visible: Boolean) {
        RadioServiceBridge.setUiVisible(visible)
        if (visible) {
            startHistoryPolling()
        } else {
            historyPollingJob?.cancel()
            historyPollingJob = null
        }
    }

    fun handleExternalAutoPlay() {
        playerController.play()
    }

    private fun startHistoryPolling() {
        if (historyPollingJob?.isActive == true) return
        historyPollingJob = viewModelScope.launch {
            while (isActive) {
                delay(StationConfig.HISTORY_POLL_INTERVAL_MS)
                refreshHistory(silent = true)
            }
        }
    }

    fun refreshStationCatalog() {
        viewModelScope.launch {
            stationCatalogState.update { it.copy(isRefreshing = true) }
            val nowJob = launch {
                RadioRepository.fetchNowPlaying()?.let { fresh ->
                    val prev = RadioServiceBridge.liveMetadata.value
                    val mergedArt = fresh.artworkUrl ?: if (prev.currentTrack?.raw == fresh.currentTrack?.raw) {
                        prev.artworkUrl
                    } else {
                        null
                    }
                    RadioServiceBridge.updateMetadata(fresh.copy(artworkUrl = mergedArt))
                }
            }
            val histJob = launch { refreshHistory(silent = false) }
            val schedJob = launch { refreshSchedule(silent = false) }
            nowJob.join()
            histJob.join()
            schedJob.join()
            stationCatalogState.update { it.copy(isRefreshing = false) }
        }
    }

    fun retryHistory() {
        viewModelScope.launch {
            refreshHistory(silent = false)
        }
    }

    fun retrySchedule() {
        viewModelScope.launch {
            refreshSchedule(silent = false)
        }
    }

    private suspend fun refreshHistory(silent: Boolean) {
        if (!silent && stationCatalogState.value.history.isEmpty()) {
            stationCatalogState.update { it.copy(isHistoryLoading = true, historyError = null) }
        }
        val result = RadioRepository.fetchRecentHistoryResult()
        result.onSuccess { list ->
            stationCatalogState.update { state ->
                state.copy(
                    history = if (list.isNotEmpty()) list else state.history,
                    isHistoryLoading = false,
                    historyError = null,
                )
            }
        }.onFailure { err ->
            stationCatalogState.update { state ->
                state.copy(
                    isHistoryLoading = false,
                    historyError = if (state.history.isEmpty()) {
                        err.message ?: "No se pudo cargar el historial. Revisa tu conexión."
                    } else {
                        null
                    },
                )
            }
        }
    }

    private suspend fun refreshSchedule(silent: Boolean) {
        if (!silent && stationCatalogState.value.schedule.days.isEmpty()) {
            stationCatalogState.update { it.copy(isScheduleLoading = true, scheduleError = null) }
        }
        val result = RadioRepository.fetchWeeklySchedule()
        result.onSuccess { schedule ->
            stationCatalogState.update { state ->
                state.copy(
                    schedule = if (schedule.days.isNotEmpty()) schedule else state.schedule,
                    isScheduleLoading = false,
                    scheduleError = null,
                )
            }
        }.onFailure { err ->
            stationCatalogState.update { state ->
                state.copy(
                    isScheduleLoading = false,
                    scheduleError = if (state.schedule.days.isEmpty()) {
                        err.message ?: "No se pudo cargar la programación semanal."
                    } else {
                        null
                    },
                )
            }
        }
    }

    fun selectTab(tab: RadioTab) {
        selectedTab.value = tab
    }

    fun openSettings() {
        refreshCacheSize()
        cacheUiState.update { it.copy(statusMessage = null) }
        isSettingsOpen.value = true
    }

    fun closeSettings() {
        isSettingsOpen.value = false
    }

    fun openSleepTimer() {
        isSettingsOpen.value = false
        isSleepTimerOpen.value = true
    }

    fun closeSleepTimer() {
        isSleepTimerOpen.value = false
    }

    fun openRadioAlarm() {
        isSettingsOpen.value = false
        isRadioAlarmOpen.value = true
    }

    fun closeRadioAlarm() {
        isRadioAlarmOpen.value = false
    }

    fun saveRadioAlarm(config: RadioAlarmConfig) {
        viewModelScope.launch {
            prefsRepo.saveRadioAlarm(config)
            if (config.enabled) {
                RadioAlarmScheduler.scheduleRadioAlarm(getApplication(), config)
            } else {
                RadioAlarmScheduler.cancelRadioAlarm(getApplication())
            }
        }
    }

    fun toggleProgramReminder(slot: ScheduleSlot) {
        val hour = slot.startHour ?: return
        val minute = slot.startMinute ?: return
        viewModelScope.launch {
            val current = prefsRepo.programRemindersFlow.first()
            val exists = current.any { it.slotId == slot.id }
            val updated = if (exists) {
                RadioAlarmScheduler.cancelProgramReminder(getApplication(), slot.id)
                current.filterNot { it.slotId == slot.id }
            } else {
                val reminder = ProgramReminder(
                    slotId = slot.id,
                    dayOfWeek = slot.dayOfWeek,
                    startHour = hour,
                    startMinute = minute,
                    leadMinutes = 10,
                    title = slot.title,
                )
                RadioAlarmScheduler.scheduleProgramReminder(getApplication(), reminder)
                current + reminder
            }
            prefsRepo.saveProgramReminders(updated)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        playerController.setSleepTimerMinutes(minutes)
    }

    fun setSleepTimerEndOfTrack() {
        playerController.setSleepTimerEndOfTrack()
    }

    fun cancelSleepTimer() {
        playerController.cancelSleepTimer()
    }

    fun openPermissionsDialog() {
        isSettingsOpen.value = false
        isPermissionsDialogOpen.value = true
    }

    fun openAbout() {
        isSettingsOpen.value = false
        isAboutOpen.value = true
    }

    fun closeAbout() {
        isAboutOpen.value = false
    }

    fun completePermissionsOnboarding() {
        isPermissionsDialogOpen.value = false
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(true)
        }
    }

    /**
     * F6: On-demand clean spoken summary of what is playing, live DJ, and next song
     * without interrupting or ducking the radio stream.
     */
    fun announceWhatIsPlaying() {
        val metadata = RadioServiceBridge.liveMetadata.value
        val track = metadata.currentTrack
        val dj = metadata.djName.trim()
        val next = metadata.nextTrack

        val summary = buildString {
            if (track != null) {
                append("Sonando ahora: ")
                append(track.title)
                if (track.artist.isNotBlank() && track.artist != StationConfig.STATION_NAME) {
                    append(", de ")
                    append(track.artist)
                }
                append(".")
            } else {
                append("Escuchando ${StationConfig.STATION_NAME} en vivo.")
            }
            if (dj.isNotBlank()) {
                append(" En cabina en vivo: ")
                append(dj)
                append(".")
            }
            if (next != null) {
                append(" A continuación: ")
                append(next.displayLine)
                append(".")
            }
        }

        announcementState.update {
            AnnouncementBundle(message = summary, sequence = it.sequence + 1)
        }
        announcementClearJob?.cancel()
        announcementClearJob = viewModelScope.launch {
            delay(5_000L)
            announcementState.update { it.copy(message = null) }
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            val bytes = BahiaRadioApplication.computeCacheSizeBytes(getApplication())
            val label = when {
                bytes < 1024L -> "0 KB"
                bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
                else -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
            }
            cacheUiState.update { it.copy(sizeLabel = label) }
        }
    }

    fun clearAppCaches() {
        viewModelScope.launch {
            BahiaRadioApplication.clearAppCaches(getApplication())
            refreshCacheSize()
            cacheUiState.update {
                it.copy(statusMessage = "Caché temporal limpiada. Tus favoritas y ajustes siguen intactos.")
            }
        }
    }

    fun toggleCurrentTrackFavorite() {
        val track = RadioServiceBridge.liveMetadata.value.currentTrack ?: return
        viewModelScope.launch {
            prefsRepo.toggleFavorite(track.title, track.artist)
        }
    }

    fun toggleTrackFavorite(title: String, artist: String) {
        viewModelScope.launch {
            prefsRepo.toggleFavorite(title, artist)
        }
    }

    fun removeFavorite(key: String) {
        viewModelScope.launch {
            prefsRepo.removeFavorite(key)
        }
    }

    fun openSongRequest(prefillQuery: String? = null) {
        songRequestState.update {
            it.copy(
                isOpen = true,
                query = prefillQuery ?: it.query,
                feedbackMessage = null,
                feedbackIsError = false,
            )
        }
        if (!prefillQuery.isNullOrBlank()) {
            searchSongCatalog()
        }
    }

    fun closeSongRequest() {
        songRequestState.update { it.copy(isOpen = false) }
    }

    fun updateSongRequestQuery(newQuery: String) {
        songRequestState.update { it.copy(query = newQuery) }
    }

    fun searchSongCatalog() {
        val currentQuery = songRequestState.value.query.trim()
        // C6: Cancel any prior in-flight search so slow older responses never overwrite newer results
        songSearchJob?.cancel()
        songSearchJob = viewModelScope.launch {
            songRequestState.update {
                it.copy(
                    isSearching = true,
                    feedbackMessage = null,
                    feedbackIsError = false,
                )
            }
            val result = RadioRepository.searchRequestCatalog(currentQuery)
            songRequestState.update {
                it.copy(
                    isSearching = false,
                    results = result.tracks,
                    summaryMessage = result.summaryMessage,
                    feedbackMessage = result.errorMessage,
                    feedbackIsError = result.errorMessage != null,
                )
            }
        }
    }

    fun submitSongRequest(track: RequestableTrack) {
        val currentQuery = songRequestState.value.query
        viewModelScope.launch {
            songRequestState.update {
                it.copy(
                    requestingTrackId = track.trackId,
                    feedbackMessage = null,
                    feedbackIsError = false,
                )
            }
            val response = RadioRepository.submitSongRequest(track, currentQuery)
            songRequestState.update { state ->
                state.copy(
                    requestingTrackId = null,
                    requestedTrackIds = if (response.success) {
                        state.requestedTrackIds + track.trackId
                    } else {
                        state.requestedTrackIds
                    },
                    feedbackMessage = response.message,
                    feedbackIsError = !response.success,
                )
            }
        }
    }

    fun checkForUpdates(manual: Boolean) {
        if (appUpdateState.value.isChecking) return
        viewModelScope.launch {
            appUpdateState.update {
                it.copy(
                    isChecking = true,
                    settingsStatusMessage = if (manual) "Buscando actualizaciones…" else it.settingsStatusMessage,
                    dialogError = null,
                )
            }

            when (val outcome = AppUpdateManager.checkForUpdate(BuildConfig.VERSION_NAME)) {
                is UpdateCheckOutcome.Available -> {
                    appUpdateState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = outcome.info,
                            isDialogVisible = true,
                            settingsStatusMessage = "Nueva versión ${outcome.info.versionTag} disponible",
                            dialogError = null,
                        )
                    }
                }

                is UpdateCheckOutcome.UpToDate -> {
                    appUpdateState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = null,
                            settingsStatusMessage = if (manual) {
                                "Tienes la última versión (v${outcome.currentVersion})"
                            } else {
                                null
                            },
                        )
                    }
                }

                is UpdateCheckOutcome.Error -> {
                    appUpdateState.update {
                        it.copy(
                            isChecking = false,
                            settingsStatusMessage = if (manual) outcome.message else it.settingsStatusMessage,
                        )
                    }
                }
            }
        }
    }

    fun openUpdateDialog() {
        if (appUpdateState.value.availableUpdate != null) {
            isSettingsOpen.value = false
            appUpdateState.update { it.copy(isDialogVisible = true, dialogError = null) }
        }
    }

    fun dismissUpdateDialog() {
        appUpdateState.update { it.copy(isDialogVisible = false) }
    }

    fun downloadUpdateApk(onReadyToInstall: (File) -> Unit) {
        val info = appUpdateState.value.availableUpdate ?: return
        if (appUpdateState.value.isDownloading) return

        viewModelScope.launch {
            appUpdateState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    dialogError = null,
                    needsInstallPermission = false,
                )
            }

            val result = AppUpdateManager.downloadApk(
                context = getApplication(),
                info = info,
                onProgress = { progress ->
                    appUpdateState.update { it.copy(downloadProgress = progress) }
                },
            )

            result.onSuccess { file ->
                appUpdateState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 1f,
                        downloadedApkFile = file,
                    )
                }
                onReadyToInstall(file)
            }.onFailure { err ->
                appUpdateState.update {
                    it.copy(
                        isDownloading = false,
                        dialogError = err.message ?: "Error al descargar la actualización.",
                    )
                }
            }
        }
    }

    fun markNeedsInstallPermission(needed: Boolean) {
        appUpdateState.update { it.copy(needsInstallPermission = needed) }
    }

    fun setUpdateDialogError(message: String) {
        appUpdateState.update { it.copy(dialogError = message) }
    }

    fun togglePlayPause() {
        playerController.togglePlayPause()
    }

    fun reconnectStream() {
        playerController.reconnect()
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setLiquidGlassEnabled(enabled)
        }
    }

    fun setAutoPlayOnStart(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoPlayOnStart(enabled)
        }
    }

    fun setLiveDjAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setLiveDjAlertsEnabled(enabled)
        }
    }

    fun setStreamPreference(preference: StreamPreference) {
        viewModelScope.launch {
            prefsRepo.setStreamPreference(preference)
            playerController.applyStreamPreference(preference)
        }
    }

    fun setAudioProfile(profile: AudioProfile) {
        viewModelScope.launch {
            prefsRepo.setAudioProfile(profile)
            playerController.applyAudioProfile(profile)
        }
    }

    override fun onCleared() {
        RadioServiceBridge.setUiVisible(false)
        playerController.release()
        super.onCleared()
    }

    private data class SheetPrimaryFlags(
        val tab: RadioTab,
        val settingsOpen: Boolean,
        val sleepTimerOpen: Boolean,
        val radioAlarmOpen: Boolean,
    )

    private data class SheetSecondaryFlags(
        val permissionsOpen: Boolean,
        val aboutOpen: Boolean,
        val songRequest: SongRequestUiState,
    )

    private data class ModalUiBundle(
        val tab: RadioTab,
        val settingsOpen: Boolean,
        val sleepTimerOpen: Boolean,
        val radioAlarmOpen: Boolean,
        val permissionsOpen: Boolean,
        val aboutOpen: Boolean,
        val songRequest: SongRequestUiState,
    )

    private data class UserLibraryBundle(
        val catalog: StationCatalogUiState,
        val favorites: List<FavoriteSong>,
        val radioAlarm: RadioAlarmConfig,
        val programReminders: List<ProgramReminder>,
        val sleepTimer: SleepTimerStatus,
    )

    private data class CacheUiBundle(
        val sizeLabel: String = "Calculando…",
        val statusMessage: String? = null,
    )

    private data class AnnouncementBundle(
        val message: String? = null,
        val sequence: Int = 0,
    )

    private data class ExtrasUiBundle(
        val colors: DynamicBackdropColors,
        val cacheUi: CacheUiBundle,
        val announcement: AnnouncementBundle,
        val appUpdate: AppUpdateUiState,
    )
}
