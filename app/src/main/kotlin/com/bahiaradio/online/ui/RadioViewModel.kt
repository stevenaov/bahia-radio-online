package com.bahiaradio.online.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bahiaradio.online.BuildConfig
import com.bahiaradio.online.data.AppUpdateInfo
import com.bahiaradio.online.data.AppUpdateManager
import com.bahiaradio.online.data.FavoriteSong
import com.bahiaradio.online.data.HistoryTrack
import com.bahiaradio.online.data.LiveMetadata
import com.bahiaradio.online.data.RadioRepository
import com.bahiaradio.online.data.RequestableTrack
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.data.StreamPreference
import com.bahiaradio.online.data.StreamSource
import com.bahiaradio.online.data.UpdateCheckOutcome
import com.bahiaradio.online.data.UserPreferences
import com.bahiaradio.online.data.UserPreferencesRepository
import com.bahiaradio.online.player.PlayerConnectionState
import com.bahiaradio.online.player.RadioPlayerController
import com.bahiaradio.online.player.RadioServiceBridge
import com.bahiaradio.online.player.ServiceTransportStatus
import com.bahiaradio.online.player.SleepTimerStatus
import com.bahiaradio.online.ui.components.readAppPermissionsStatus
import com.bahiaradio.online.ui.theme.DynamicBackdropColors
import com.bahiaradio.online.ui.theme.DynamicPaletteExtractor
import java.io.File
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

data class RadioUiState(
    val selectedTab: RadioTab = RadioTab.LIVE,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isConnected: Boolean = false,
    val activeStream: StreamSource = StreamSource.DIRECT,
    val statusNotice: String? = null,
    val metadata: LiveMetadata = LiveMetadata(),
    val sleepTimer: SleepTimerStatus = SleepTimerStatus(),
    val estimatedElapsedSeconds: Int = 0,
    val history: List<HistoryTrack> = emptyList(),
    val favorites: List<FavoriteSong> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val dynamicColors: DynamicBackdropColors = DynamicBackdropColors(),
    val isSettingsOpen: Boolean = false,
    val isSleepTimerOpen: Boolean = false,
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
    private val isPermissionsDialogOpen = MutableStateFlow(false)
    private val isAboutOpen = MutableStateFlow(false)
    private val songRequestState = MutableStateFlow(SongRequestUiState())
    private val appUpdateState = MutableStateFlow(AppUpdateUiState())
    private val historyTracks = MutableStateFlow<List<HistoryTrack>>(emptyList())
    private val dynamicColors = MutableStateFlow(DynamicBackdropColors())
    private val tickerElapsedMs = MutableStateFlow(SystemClock.elapsedRealtime())

    private val modalsFlow = combine(
        combine(
            selectedTab,
            isSettingsOpen,
            isSleepTimerOpen,
            isPermissionsDialogOpen,
            isAboutOpen,
        ) { tab, settings, sleepOpen, permsOpen, aboutOpen ->
            SheetFlagsBundle(tab, settings, sleepOpen, permsOpen, aboutOpen)
        },
        songRequestState,
    ) { flags, reqState ->
        ModalUiBundle(
            tab = flags.tab,
            settingsOpen = flags.settingsOpen,
            sleepTimerOpen = flags.sleepTimerOpen,
            permissionsOpen = flags.permissionsOpen,
            aboutOpen = flags.aboutOpen,
            songRequest = reqState,
        )
    }

    private val catalogFlow = combine(
        historyTracks,
        prefsRepo.favoritesFlow,
        RadioServiceBridge.sleepTimerStatus,
        dynamicColors,
        tickerElapsedMs,
    ) { hist, favs, sleepStatus, colors, nowMs ->
        CatalogUiBundle(hist, favs, sleepStatus, colors, nowMs)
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
        modalsFlow,
        catalogFlow,
        appUpdateState,
    ) { (player, transport, metadata): Triple<PlayerConnectionState, ServiceTransportStatus, LiveMetadata>,
        prefs: UserPreferences,
        modals: ModalUiBundle,
        catalog: CatalogUiBundle,
        updState: AppUpdateUiState ->

        val deltaSeconds = if (metadata.fetchedAtElapsedRealtimeMs > 0L && metadata.durationSeconds > 0) {
            ((catalog.nowMs - metadata.fetchedAtElapsedRealtimeMs) / 1000L).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val computedElapsed = if (metadata.durationSeconds > 0) {
            (metadata.elapsedSeconds + deltaSeconds).coerceIn(0, metadata.durationSeconds)
        } else {
            0
        }

        RadioUiState(
            selectedTab = modals.tab,
            isPlaying = player.isPlaying,
            isBuffering = player.isBuffering || transport.isReconnecting,
            isConnected = player.isConnected,
            activeStream = transport.activeStream,
            statusNotice = transport.statusNotice,
            metadata = metadata,
            sleepTimer = catalog.sleepTimer,
            estimatedElapsedSeconds = computedElapsed,
            history = catalog.history,
            favorites = catalog.favorites,
            preferences = prefs,
            dynamicColors = if (prefs.liquidGlassEnabled) catalog.colors else DynamicBackdropColors(),
            isSettingsOpen = modals.settingsOpen,
            isSleepTimerOpen = modals.sleepTimerOpen,
            isPermissionsDialogOpen = modals.permissionsOpen,
            isAboutOpen = modals.aboutOpen,
            songRequest = modals.songRequest,
            appUpdate = updState,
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

        viewModelScope.launch {
            if (RadioServiceBridge.liveMetadata.value.currentTrack == null) {
                RadioRepository.fetchNowPlaying()?.let { RadioServiceBridge.updateMetadata(it) }
            }
        }

        // Silent background check for a newer GitHub Release after initial launch settles
        viewModelScope.launch {
            delay(2_800L)
            checkForUpdates(manual = false)
        }

        viewModelScope.launch {
            while (isActive) {
                val list = RadioRepository.fetchRecentHistory()
                if (list.isNotEmpty()) {
                    historyTracks.value = list
                }
                delay(StationConfig.HISTORY_POLL_INTERVAL_MS)
            }
        }

        viewModelScope.launch {
            while (isActive) {
                tickerElapsedMs.value = SystemClock.elapsedRealtime()
                delay(1_000L)
            }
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
    }

    fun selectTab(tab: RadioTab) {
        selectedTab.value = tab
    }

    fun openSettings() {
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
        viewModelScope.launch {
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

    override fun onCleared() {
        playerController.release()
        super.onCleared()
    }

    private data class SheetFlagsBundle(
        val tab: RadioTab,
        val settingsOpen: Boolean,
        val sleepTimerOpen: Boolean,
        val permissionsOpen: Boolean,
        val aboutOpen: Boolean,
    )

    private data class ModalUiBundle(
        val tab: RadioTab,
        val settingsOpen: Boolean,
        val sleepTimerOpen: Boolean,
        val permissionsOpen: Boolean,
        val aboutOpen: Boolean,
        val songRequest: SongRequestUiState,
    )

    private data class CatalogUiBundle(
        val history: List<HistoryTrack>,
        val favorites: List<FavoriteSong>,
        val sleepTimer: SleepTimerStatus,
        val colors: DynamicBackdropColors,
        val nowMs: Long,
    )
}
