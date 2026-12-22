package com.bahiaradio.online.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Bundle
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommands
import androidx.media3.session.SessionResult
import com.bahiaradio.online.MainActivity
import com.bahiaradio.online.R
import com.bahiaradio.online.data.AudioProfile
import com.bahiaradio.online.data.MetadataOrigin
import com.bahiaradio.online.data.ParsedTrack
import com.bahiaradio.online.data.RadioRepository
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.data.StreamPreference
import com.bahiaradio.online.data.StreamSource
import com.bahiaradio.online.data.TrackParser
import com.bahiaradio.online.data.UserPreferencesRepository
import com.bahiaradio.online.tile.RadioQuickTileService
import com.bahiaradio.online.widget.BahiaRadioWidgetProvider
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaLibraryService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var exoPlayer: ExoPlayer
    private lateinit var forwardingPlayer: LiveMetadataForwardingPlayer
    private var mediaLibrarySession: MediaLibrarySession? = null

    private val fallbackManager = StreamFallbackManager()
    private val liveDjTracker = LiveDjTransitionTracker()
    private val audioProfileManager = AudioProfileManager()

    @Volatile
    private var liveDjAlertsEnabled: Boolean = true
    @Volatile
    private var activeAudioProfile: AudioProfile = AudioProfile.NORMAL

    private var reconnectJob: Job? = null
    private var metadataPollingJob: Job? = null
    private var artworkResolutionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var fadeOutJob: Job? = null
    private var fadeInJob: Job? = null
    private var consecutiveCycleFailures = 0
    private var lastArtworkQuery: String? = null

    // Connectivity auto-reconnect tracking (default network only, avoids false secondary-network drops)
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var activeNetworkId: Long? = null
    private var needsReconnectOnNetwork = false

    override fun onCreate() {
        super.onCreate()
        RadioRepository.init(applicationContext)

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_notification_radio)
            }
        setMediaNotificationProvider(notificationProvider)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs
                45_000, // maxBufferMs
                1_500,  // bufferForPlaybackMs (fast live startup)
                3_000,  // bufferForPlaybackAfterRebufferMs
            )
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        exoPlayer.addListener(rawPlayerListener)

        // Synchronously attach default primary stream so cold-start play() NEVER hits an empty player
        val defaultSource = fallbackManager.currentSource
        exoPlayer.setMediaItem(fallbackManager.buildMediaItem(defaultSource))
        exoPlayer.prepare()

        forwardingPlayer = LiveMetadataForwardingPlayer(
            player = exoPlayer,
            onEmptyMediaItemPlayRequested = {
                loadStream(fallbackManager.resetToPrimary(), playWhenReady = true)
            },
            onRefreshLiveEdgeRequested = {
                loadStream(fallbackManager.currentSource, playWhenReady = true)
            },
        )

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            1001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaLibrarySession = MediaLibrarySession.Builder(this, forwardingPlayer, librarySessionCallback)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()

        val prefsRepo = UserPreferencesRepository(applicationContext)
        serviceScope.launch {
            val savedPrefs = prefsRepo.preferencesFlow.first()
            liveDjAlertsEnabled = savedPrefs.liveDjAlertsEnabled
            activeAudioProfile = savedPrefs.audioProfile
            audioProfileManager.attachToSession(exoPlayer.audioSessionId, savedPrefs.audioProfile)

            if (savedPrefs.streamPreference != StreamPreference.AUTO) {
                val desiredSource = fallbackManager.setPreference(savedPrefs.streamPreference)
                val shouldPlay = exoPlayer.playWhenReady || exoPlayer.isPlaying
                loadStream(desiredSource, playWhenReady = shouldPlay)
            }

            RadioServiceBridge.updateTransport {
                it.copy(
                    activeStream = fallbackManager.currentSource,
                    streamPreference = savedPrefs.streamPreference,
                    audioProfile = savedPrefs.audioProfile,
                    audioSessionId = exoPlayer.audioSessionId,
                    isPlaying = exoPlayer.isPlaying,
                    isBuffering = exoPlayer.playWhenReady && exoPlayer.playbackState == Player.STATE_BUFFERING,
                    statusNotice = null,
                    isReconnecting = false,
                )
            }
            notifyExternalSurfaces()
        }

        serviceScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                liveDjAlertsEnabled = prefs.liveDjAlertsEnabled
                if (prefs.audioProfile != activeAudioProfile) {
                    activeAudioProfile = prefs.audioProfile
                    audioProfileManager.attachToSession(exoPlayer.audioSessionId, prefs.audioProfile)
                    RadioServiceBridge.updateTransport { it.copy(audioProfile = prefs.audioProfile) }
                }
            }
        }

        // Wake metadata poller promptly whenever UI comes back to foreground
        serviceScope.launch {
            RadioServiceBridge.uiVisible.collect { visible ->
                if (visible) {
                    pollMetadataOnce()
                }
            }
        }

        LiveDjNotifier.ensureChannels(applicationContext)
        registerDefaultNetworkAutoReconnect()
        startMetadataPolling()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            RadioServiceCommands.ACTION_SERVICE_TOGGLE_PLAY -> {
                if (exoPlayer.isPlaying || (exoPlayer.playWhenReady && exoPlayer.playbackState == Player.STATE_BUFFERING)) {
                    forwardingPlayer.pause()
                } else {
                    forwardingPlayer.play()
                }
            }

            RadioServiceCommands.ACTION_SERVICE_PLAY -> {
                forwardingPlayer.play()
            }

            RadioServiceCommands.ACTION_SERVICE_PAUSE -> {
                forwardingPlayer.pause()
            }

            RadioServiceCommands.ACTION_SERVICE_ALARM_PLAY -> {
                val fadeInSec = intent.getIntExtra(RadioServiceCommands.EXTRA_FADE_IN_SECONDS, 10)
                startAlarmPlaybackWithFadeIn(fadeInSec)
            }
        }
        return result
    }

    private fun startAlarmPlaybackWithFadeIn(fadeInSeconds: Int) {
        fadeOutJob?.cancel()
        fadeInJob?.cancel()
        val durationSec = fadeInSeconds.coerceIn(3, 30)
        exoPlayer.volume = 0.08f
        loadStream(fallbackManager.resetToPrimary(), playWhenReady = true)
        fadeInJob = serviceScope.launch {
            val steps = durationSec * 4
            for (step in 1..steps) {
                if (!exoPlayer.playWhenReady) break
                val fraction = 0.08f + (0.92f * step.toFloat() / steps.toFloat())
                exoPlayer.volume = fraction.coerceIn(0.08f, 1f)
                delay(250L)
            }
            exoPlayer.volume = 1f
        }
    }

    private fun registerDefaultNetworkAutoReconnect() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        activeNetworkId = cm.activeNetwork?.networkHandle

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val newHandle = network.networkHandle
                val networkChanged = activeNetworkId != null && activeNetworkId != newHandle
                activeNetworkId = newHandle

                serviceScope.launch {
                    val shouldRecover = needsReconnectOnNetwork ||
                        (networkChanged && exoPlayer.playWhenReady && exoPlayer.playbackState != Player.STATE_READY) ||
                        (exoPlayer.playWhenReady && exoPlayer.playerError != null)

                    if (shouldRecover) {
                        needsReconnectOnNetwork = false
                        reconnectFromPrimary(
                            autoPlay = true,
                            customNotice = "Red recuperada, reconectando señal…",
                        )
                    }
                }
            }

            override fun onLost(network: Network) {
                serviceScope.launch {
                    val isCurrentDefaultLost = activeNetworkId == null || network.networkHandle == activeNetworkId
                    if (isCurrentDefaultLost && cm.activeNetwork == null) {
                        activeNetworkId = null
                        if (exoPlayer.playWhenReady) {
                            needsReconnectOnNetwork = true
                            RadioServiceBridge.updateTransport {
                                it.copy(
                                    isReconnecting = true,
                                    statusNotice = "Sin conexión. Reconectará automáticamente al volver la red…",
                                )
                            }
                        }
                    }
                }
            }
        }

        networkCallback = callback
        runCatching { cm.registerDefaultNetworkCallback(callback) }
    }

    private val librarySessionCallback = object : MediaLibrarySession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val commands = SessionCommands.Builder()
                .add(SessionCommand(RadioServiceCommands.ACTION_RECONNECT, Bundle.EMPTY))
                .add(SessionCommand(RadioServiceCommands.ACTION_SET_STREAM_PREF, Bundle.EMPTY))
                .add(SessionCommand(RadioServiceCommands.ACTION_SET_AUDIO_PROFILE, Bundle.EMPTY))
                .add(SessionCommand(RadioServiceCommands.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY))
                .add(SessionCommand(RadioServiceCommands.ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                        .addSessionCommands(commands.commands)
                        .build(),
                )
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                RadioServiceCommands.ACTION_RECONNECT -> {
                    reconnectFromPrimary(autoPlay = true)
                }

                RadioServiceCommands.ACTION_SET_STREAM_PREF -> {
                    val prefName = args.getString(RadioServiceCommands.EXTRA_STREAM_PREF)
                    val pref = prefName?.let {
                        runCatching { StreamPreference.valueOf(it) }.getOrNull()
                    } ?: StreamPreference.AUTO
                    applyStreamPreference(pref)
                }

                RadioServiceCommands.ACTION_SET_AUDIO_PROFILE -> {
                    val profileName = args.getString(RadioServiceCommands.EXTRA_AUDIO_PROFILE)
                    val profile = profileName?.let {
                        runCatching { AudioProfile.valueOf(it) }.getOrNull()
                    } ?: AudioProfile.NORMAL
                    activeAudioProfile = profile
                    audioProfileManager.attachToSession(exoPlayer.audioSessionId, profile)
                    RadioServiceBridge.updateTransport { it.copy(audioProfile = profile) }
                }

                RadioServiceCommands.ACTION_SET_SLEEP_TIMER -> {
                    val minutes = args.getInt(RadioServiceCommands.EXTRA_SLEEP_MINUTES, 0)
                    startSleepTimer(minutes)
                }

                RadioServiceCommands.ACTION_CANCEL_SLEEP_TIMER -> {
                    cancelSleepTimer()
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            return Futures.immediateFuture(LibraryResult.ofItem(AutoMediaCatalog.rootItem(), params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val items = if (parentId == AutoMediaCatalog.ROOT_ID) {
                ImmutableList.copyOf(AutoMediaCatalog.catalogChildren(RadioServiceBridge.liveMetadata.value))
            } else {
                ImmutableList.of()
            }
            return Futures.immediateFuture(LibraryResult.ofItemList(items, params))
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val item = if (mediaId == AutoMediaCatalog.ROOT_ID) {
                AutoMediaCatalog.rootItem()
            } else {
                AutoMediaCatalog.catalogChildren(RadioServiceBridge.liveMetadata.value)
                    .firstOrNull { it.mediaId == mediaId }
                    ?: AutoMediaCatalog.catalogChildren(RadioServiceBridge.liveMetadata.value).first()
            }
            return Futures.immediateFuture(LibraryResult.ofItem(item, null))
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            val resolved = mediaItems.map { item ->
                val targetSource = AutoMediaCatalog.resolveSourceForMediaId(item.mediaId)
                    ?: fallbackManager.resetToPrimary()
                val pref = when (targetSource) {
                    StreamSource.DIRECT -> StreamPreference.AUTO
                    StreamSource.HLS -> StreamPreference.HLS_ONLY
                    StreamSource.HTTPS_MP3 -> StreamPreference.HTTPS_MP3_ONLY
                }
                fallbackManager.setPreference(pref)
                RadioServiceBridge.updateTransport {
                    it.copy(activeStream = targetSource, streamPreference = pref)
                }
                fallbackManager.buildMediaItem(targetSource)
            }.toMutableList()
            return Futures.immediateFuture(resolved)
        }
    }

    private val rawPlayerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                consecutiveCycleFailures = 0
                needsReconnectOnNetwork = false
                reconnectJob?.cancel()
                audioProfileManager.attachToSession(exoPlayer.audioSessionId, activeAudioProfile)
                RadioServiceBridge.updateTransport {
                    it.copy(
                        activeStream = fallbackManager.currentSource,
                        audioSessionId = exoPlayer.audioSessionId,
                        isPlaying = exoPlayer.isPlaying,
                        isBuffering = false,
                        isReconnecting = false,
                        statusNotice = null,
                    )
                }
            } else {
                RadioServiceBridge.updateTransport {
                    it.copy(
                        isPlaying = exoPlayer.isPlaying,
                        isBuffering = exoPlayer.playWhenReady && playbackState == Player.STATE_BUFFERING,
                    )
                }
            }
            notifyExternalSurfaces()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            RadioServiceBridge.updateTransport {
                it.copy(
                    isPlaying = isPlaying,
                    isBuffering = exoPlayer.playWhenReady && exoPlayer.playbackState == Player.STATE_BUFFERING,
                    audioSessionId = exoPlayer.audioSessionId,
                )
            }
            if (isPlaying) {
                audioProfileManager.attachToSession(exoPlayer.audioSessionId, activeAudioProfile)
                serviceScope.launch { pollMetadataOnce() }
            }
            notifyExternalSurfaces()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (playWhenReady) {
                fadeOutJob?.cancel()
                if (fadeInJob?.isActive != true) {
                    exoPlayer.volume = 1f
                }
            } else {
                fadeInJob?.cancel()
                needsReconnectOnNetwork = false
            }
            RadioServiceBridge.updateTransport {
                it.copy(
                    isPlaying = exoPlayer.isPlaying,
                    isBuffering = playWhenReady && exoPlayer.playbackState == Player.STATE_BUFFERING,
                )
            }
            notifyExternalSurfaces()
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            audioProfileManager.attachToSession(audioSessionId, activeAudioProfile)
            RadioServiceBridge.updateTransport { it.copy(audioSessionId = audioSessionId) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val shouldResume = exoPlayer.playWhenReady
            val nextFallback = fallbackManager.advanceFallback()

            if (nextFallback != null) {
                RadioServiceBridge.updateTransport {
                    it.copy(
                        activeStream = nextFallback,
                        isPlaying = false,
                        isBuffering = shouldResume,
                        isReconnecting = true,
                        statusNotice = "Cambiando a ${nextFallback.label} por red inestable…",
                    )
                }
                loadStream(nextFallback, playWhenReady = shouldResume)
            } else {
                if (shouldResume) {
                    needsReconnectOnNetwork = true
                }
                consecutiveCycleFailures++
                val retryDelayMs = (3_000L * consecutiveCycleFailures.coerceAtMost(4))
                RadioServiceBridge.updateTransport {
                    it.copy(
                        isPlaying = false,
                        isBuffering = shouldResume,
                        isReconnecting = true,
                        statusNotice = "Sin señal estable. Reintentando en ${retryDelayMs / 1000}s…",
                    )
                }
                reconnectJob?.cancel()
                reconnectJob = serviceScope.launch {
                    delay(retryDelayMs)
                    val primary = fallbackManager.resetToPrimary()
                    loadStream(primary, playWhenReady = shouldResume)
                }
            }
            notifyExternalSurfaces()
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            // ICY metadata fallback if the public JSON API has not provided a track title.
            val icyRaw = mediaMetadata.title?.toString()?.trim()
                ?: mediaMetadata.displayTitle?.toString()?.trim()
                ?: ""
            if (icyRaw.isBlank() || icyRaw.equals(StationConfig.STATION_NAME, ignoreCase = true)) {
                return
            }

            val currentApi = RadioServiceBridge.liveMetadata.value
            val apiIsStale = currentApi.origin != MetadataOrigin.API ||
                (SystemClock.elapsedRealtime() - currentApi.fetchedAtElapsedRealtimeMs) > 30_000L

            if (apiIsStale) {
                val parsed = TrackParser.parse(icyRaw)
                if (parsed != null) {
                    RadioServiceBridge.updateMetadata(
                        currentApi.copy(
                            isOnline = true,
                            currentTrack = parsed,
                            fetchedAtElapsedRealtimeMs = SystemClock.elapsedRealtime(),
                            origin = MetadataOrigin.ICY,
                        ),
                    )
                    notifyExternalSurfaces()
                }
            }
        }
    }

    private fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        fadeOutJob?.cancel()
        exoPlayer.volume = 1f

        if (minutes == RadioServiceCommands.SLEEP_END_OF_TRACK) {
            val currentRaw = RadioServiceBridge.liveMetadata.value.currentTrack?.raw
            RadioServiceBridge.updateSleepTimer(
                SleepTimerStatus(
                    mode = SleepTimerMode.END_OF_TRACK,
                    remainingSeconds = 0,
                    selectedPresetMinutes = null,
                    targetTrackRaw = currentRaw,
                ),
            )
            return
        }

        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }

        var remaining = minutes * 60
        RadioServiceBridge.updateSleepTimer(
            SleepTimerStatus(
                mode = SleepTimerMode.COUNTDOWN,
                remainingSeconds = remaining,
                selectedPresetMinutes = minutes,
            ),
        )

        sleepTimerJob = serviceScope.launch {
            while (isActive && remaining > 0) {
                delay(1_000L)
                remaining--
                RadioServiceBridge.updateSleepTimer(
                    SleepTimerStatus(
                        mode = SleepTimerMode.COUNTDOWN,
                        remainingSeconds = remaining,
                        selectedPresetMinutes = minutes,
                    ),
                )
            }
            if (isActive) {
                fadeOutAndPause()
            }
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        fadeOutJob?.cancel()
        exoPlayer.volume = 1f
        RadioServiceBridge.updateSleepTimer(SleepTimerStatus(mode = SleepTimerMode.OFF))
    }

    private fun fadeOutAndPause() {
        sleepTimerJob?.cancel()
        fadeOutJob?.cancel()
        fadeInJob?.cancel()
        RadioServiceBridge.updateSleepTimer(SleepTimerStatus(mode = SleepTimerMode.OFF))

        if (!exoPlayer.isPlaying && !exoPlayer.playWhenReady) {
            exoPlayer.volume = 1f
            return
        }

        fadeOutJob = serviceScope.launch {
            val steps = 25
            for (step in steps downTo 1) {
                exoPlayer.volume = step.toFloat() / steps.toFloat()
                delay(200L)
            }
            exoPlayer.pause()
            exoPlayer.volume = 1f
        }
    }

    private fun applyStreamPreference(pref: StreamPreference) {
        val wasPlaying = exoPlayer.playWhenReady || exoPlayer.isPlaying
        val source = fallbackManager.setPreference(pref)
        consecutiveCycleFailures = 0
        needsReconnectOnNetwork = false
        reconnectJob?.cancel()
        RadioServiceBridge.updateTransport {
            it.copy(
                activeStream = source,
                streamPreference = pref,
                statusNotice = if (wasPlaying) "Conectando a ${source.label}…" else null,
                isReconnecting = wasPlaying,
            )
        }
        loadStream(source, playWhenReady = wasPlaying)
    }

    private fun reconnectFromPrimary(
        autoPlay: Boolean,
        customNotice: String? = null,
    ) {
        reconnectJob?.cancel()
        consecutiveCycleFailures = 0
        val primary = fallbackManager.resetToPrimary()
        RadioServiceBridge.updateTransport {
            it.copy(
                activeStream = primary,
                isReconnecting = true,
                statusNotice = customNotice ?: "Reconectando a ${primary.label}…",
            )
        }
        loadStream(primary, playWhenReady = autoPlay)
    }

    private fun loadStream(source: StreamSource, playWhenReady: Boolean) {
        exoPlayer.setMediaItem(fallbackManager.buildMediaItem(source))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = playWhenReady
    }

    private fun startMetadataPolling() {
        metadataPollingJob?.cancel()
        metadataPollingJob = serviceScope.launch {
            while (isActive) {
                pollMetadataOnce()
                val isActiveSession = exoPlayer.isPlaying ||
                    exoPlayer.playWhenReady ||
                    RadioServiceBridge.uiVisible.value
                val intervalMs = if (isActiveSession) {
                    StationConfig.METADATA_POLL_ACTIVE_INTERVAL_MS
                } else {
                    StationConfig.METADATA_POLL_IDLE_INTERVAL_MS
                }
                delay(intervalMs)
            }
        }
    }

    private suspend fun pollMetadataOnce() {
        val fetched = RadioRepository.fetchNowPlaying() ?: return
        val previous = RadioServiceBridge.liveMetadata.value

        // Preserve already-resolved artwork if same track to avoid flicker
        val sameTrack = previous.currentTrack?.raw == fetched.currentTrack?.raw
        val mergedArtwork = fetched.artworkUrl ?: if (sameTrack) previous.artworkUrl else null
        val metadata = fetched.copy(artworkUrl = mergedArtwork)

        RadioServiceBridge.updateMetadata(metadata)
        forwardingPlayer.updateApiMetadata(
            title = metadata.currentTrack?.title ?: StationConfig.STATION_NAME,
            artist = metadata.currentTrack?.artist,
            artworkUrl = metadata.artworkUrl,
            djName = metadata.djName,
        )

        val announcedDj = liveDjTracker.onPolledDjName(metadata.djName)
        if (announcedDj != null && liveDjAlertsEnabled) {
            LiveDjNotifier.notifyLiveDj(applicationContext, announcedDj)
        }

        // Trigger smooth fade-out if Sleep Timer is set to "Al terminar esta canción" and playing
        val timer = RadioServiceBridge.sleepTimerStatus.value
        val newRaw = metadata.currentTrack?.raw
        if (timer.mode == SleepTimerMode.END_OF_TRACK && !newRaw.isNullOrBlank()) {
            if (timer.targetTrackRaw == null) {
                RadioServiceBridge.updateSleepTimer(timer.copy(targetTrackRaw = newRaw))
            } else if (timer.targetTrackRaw != newRaw && (exoPlayer.isPlaying || exoPlayer.playWhenReady)) {
                fadeOutAndPause()
            }
        }

        // Resolve HD cover art asynchronously so title/artist/DJ never wait for iTunes
        val track = metadata.currentTrack
        if (track != null && metadata.artworkUrl == null) {
            resolveArtworkAsync(track)
        } else if (track == null) {
            lastArtworkQuery = null
        }

        if (!sameTrack || previous.djName != metadata.djName) {
            notifyExternalSurfaces()
        }
    }

    private fun resolveArtworkAsync(track: ParsedTrack) {
        val query = track.searchQuery.trim()
        if (query.length < 3) return
        if (query == lastArtworkQuery && artworkResolutionJob?.isActive == true) return
        lastArtworkQuery = query

        artworkResolutionJob?.cancel()
        artworkResolutionJob = serviceScope.launch {
            val resolvedUrl = RadioRepository.resolveArtworkUrl(track)
            if (!resolvedUrl.isNullOrBlank()) {
                val latest = RadioServiceBridge.liveMetadata.value
                if (latest.currentTrack?.raw == track.raw && latest.artworkUrl != resolvedUrl) {
                    val updated = latest.copy(artworkUrl = resolvedUrl)
                    RadioServiceBridge.updateMetadata(updated)
                    forwardingPlayer.updateApiMetadata(
                        title = updated.currentTrack?.title ?: StationConfig.STATION_NAME,
                        artist = updated.currentTrack?.artist,
                        artworkUrl = updated.artworkUrl,
                        djName = updated.djName,
                    )
                    notifyExternalSurfaces()
                }
            }
        }
    }

    private fun notifyExternalSurfaces() {
        BahiaRadioWidgetProvider.requestUpdate(applicationContext)
        RadioQuickTileService.requestUpdate(applicationContext)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaLibrarySession?.player
        if (player == null || !player.playWhenReady || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        networkCallback?.let { cb ->
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        sleepTimerJob?.cancel()
        fadeOutJob?.cancel()
        fadeInJob?.cancel()
        artworkResolutionJob?.cancel()
        metadataPollingJob?.cancel()
        reconnectJob?.cancel()
        serviceScope.cancel()
        audioProfileManager.release()
        exoPlayer.removeListener(rawPlayerListener)
        mediaLibrarySession?.run {
            exoPlayer.release()
            release()
            mediaLibrarySession = null
        }
        RadioServiceBridge.updateTransport {
            it.copy(isPlaying = false, isBuffering = false, isReconnecting = false)
        }
        notifyExternalSurfaces()
        super.onDestroy()
    }
}
