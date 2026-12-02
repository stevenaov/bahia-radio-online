package com.bahiaradio.online.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionCommands
import androidx.media3.session.SessionResult
import com.bahiaradio.online.MainActivity
import com.bahiaradio.online.R
import com.bahiaradio.online.data.MetadataOrigin
import com.bahiaradio.online.data.RadioRepository
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.data.StreamPreference
import com.bahiaradio.online.data.StreamSource
import com.bahiaradio.online.data.TrackParser
import com.bahiaradio.online.data.UserPreferencesRepository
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
class RadioPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var exoPlayer: ExoPlayer
    private lateinit var forwardingPlayer: LiveMetadataForwardingPlayer
    private var mediaSession: MediaSession? = null

    private val fallbackManager = StreamFallbackManager()
    private val liveDjTracker = LiveDjTransitionTracker()
    @Volatile
    private var liveDjAlertsEnabled: Boolean = true
    private var reconnectJob: Job? = null
    private var metadataPollingJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var fadeOutJob: Job? = null
    private var consecutiveCycleFailures = 0

    // Connectivity auto-reconnect tracking
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var activeNetworkId: Long? = null
    private var needsReconnectOnNetwork = false

    override fun onCreate() {
        super.onCreate()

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
        forwardingPlayer = LiveMetadataForwardingPlayer(exoPlayer)

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            1001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, forwardingPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .build()

        val prefsRepo = UserPreferencesRepository(applicationContext)
        serviceScope.launch {
            val savedPrefs = prefsRepo.preferencesFlow.first()
            liveDjAlertsEnabled = savedPrefs.liveDjAlertsEnabled
            val initialSource = fallbackManager.setPreference(savedPrefs.streamPreference)
            RadioServiceBridge.updateTransport {
                it.copy(
                    activeStream = initialSource,
                    streamPreference = savedPrefs.streamPreference,
                    statusNotice = null,
                    isReconnecting = false,
                )
            }
            exoPlayer.setMediaItem(fallbackManager.buildMediaItem(initialSource))
            exoPlayer.prepare()
        }

        serviceScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                liveDjAlertsEnabled = prefs.liveDjAlertsEnabled
            }
        }

        LiveDjNotifier.ensureChannel(applicationContext)
        registerNetworkAutoReconnect()
        startMetadataPolling()
    }

    private fun registerNetworkAutoReconnect() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        activeNetworkId = cm.activeNetwork?.networkHandle

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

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

        networkCallback = callback
        runCatching { cm.registerNetworkCallback(request, callback) }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val commands = SessionCommands.Builder()
                .add(SessionCommand(RadioServiceCommands.ACTION_RECONNECT, Bundle.EMPTY))
                .add(SessionCommand(RadioServiceCommands.ACTION_SET_STREAM_PREF, Bundle.EMPTY))
                .add(SessionCommand(RadioServiceCommands.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY))
                .add(SessionCommand(RadioServiceCommands.ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY))
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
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
    }

    private val rawPlayerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                consecutiveCycleFailures = 0
                needsReconnectOnNetwork = false
                reconnectJob?.cancel()
                RadioServiceBridge.updateTransport {
                    it.copy(
                        activeStream = fallbackManager.currentSource,
                        isReconnecting = false,
                        statusNotice = null,
                    )
                }
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (playWhenReady) {
                // Ensure full volume if user resumes after a sleep-timer fade-out
                fadeOutJob?.cancel()
                exoPlayer.volume = 1f
            } else {
                needsReconnectOnNetwork = false
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val shouldResume = exoPlayer.playWhenReady
            val nextFallback = fallbackManager.advanceFallback()

            if (nextFallback != null) {
                RadioServiceBridge.updateTransport {
                    it.copy(
                        activeStream = nextFallback,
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
                val metadata = RadioRepository.fetchNowPlaying()
                if (metadata != null) {
                    RadioServiceBridge.updateMetadata(metadata)
                    forwardingPlayer.updateApiMetadata(
                        title = metadata.currentTrack?.title ?: StationConfig.STATION_NAME,
                        artist = metadata.currentTrack?.artist,
                        artworkUrl = metadata.artworkUrl,
                        djName = metadata.djName,
                    )

                    // Notify listener when a live host enters the booth (if enabled in Settings)
                    val announcedDj = liveDjTracker.onPolledDjName(metadata.djName)
                    if (announcedDj != null && liveDjAlertsEnabled) {
                        LiveDjNotifier.notifyLiveDj(applicationContext, announcedDj)
                    }

                    // Trigger smooth fade-out if Sleep Timer is set to "Al terminar esta canción"
                    val timer = RadioServiceBridge.sleepTimerStatus.value
                    val newRaw = metadata.currentTrack?.raw
                    if (timer.mode == SleepTimerMode.END_OF_TRACK && !newRaw.isNullOrBlank()) {
                        if (timer.targetTrackRaw == null) {
                            RadioServiceBridge.updateSleepTimer(timer.copy(targetTrackRaw = newRaw))
                        } else if (timer.targetTrackRaw != newRaw) {
                            fadeOutAndPause()
                        }
                    }
                }
                delay(StationConfig.METADATA_POLL_INTERVAL_MS)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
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
        metadataPollingJob?.cancel()
        reconnectJob?.cancel()
        serviceScope.cancel()
        mediaSession?.run {
            player.removeListener(rawPlayerListener)
            exoPlayer.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
