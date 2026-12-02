package com.bahiaradio.online.player

import android.app.PendingIntent
import android.content.Intent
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
import com.bahiaradio.online.data.LiveMetadata
import com.bahiaradio.online.data.MetadataOrigin
import com.bahiaradio.online.data.RadioRepository
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.data.StreamPreference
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
    private var reconnectJob: Job? = null
    private var metadataPollingJob: Job? = null
    private var consecutiveCycleFailures = 0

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

        serviceScope.launch {
            val savedPrefs = UserPreferencesRepository(applicationContext).preferencesFlow.first()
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

        startMetadataPolling()
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val commands = SessionCommands.Builder()
                .add(SessionCommand(RadioServiceCommands.ACTION_RECONNECT, Bundle.EMPTY))
                .add(SessionCommand(RadioServiceCommands.ACTION_SET_STREAM_PREF, Bundle.EMPTY))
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
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    private val rawPlayerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                consecutiveCycleFailures = 0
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

    private fun applyStreamPreference(pref: StreamPreference) {
        val wasPlaying = exoPlayer.playWhenReady || exoPlayer.isPlaying
        val source = fallbackManager.setPreference(pref)
        consecutiveCycleFailures = 0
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

    private fun reconnectFromPrimary(autoPlay: Boolean) {
        reconnectJob?.cancel()
        consecutiveCycleFailures = 0
        val primary = fallbackManager.resetToPrimary()
        RadioServiceBridge.updateTransport {
            it.copy(
                activeStream = primary,
                isReconnecting = true,
                statusNotice = "Reconectando a ${primary.label}…",
            )
        }
        loadStream(primary, playWhenReady = autoPlay)
    }

    private fun loadStream(source: com.bahiaradio.online.data.StreamSource, playWhenReady: Boolean) {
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
