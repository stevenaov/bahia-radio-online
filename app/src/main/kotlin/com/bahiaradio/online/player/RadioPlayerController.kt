package com.bahiaradio.online.player

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.bahiaradio.online.data.AudioProfile
import com.bahiaradio.online.data.StreamPreference
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

data class PlayerConnectionState(
    val isConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasError: Boolean = false,
)

class RadioPlayerController(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingPlayRequest: Boolean = false
    private var pendingAudioProfile: AudioProfile? = null

    private val _state = MutableStateFlow(PlayerConnectionState())
    val state: StateFlow<PlayerConnectionState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncState()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            syncState()
        }

        override fun onPlayerError(error: PlaybackException) {
            syncState()
        }
    }

    fun connect(autoPlayIfRequested: Boolean = false) {
        if (autoPlayIfRequested) {
            pendingPlayRequest = true
        }
        val existing = controller
        if (existing != null) {
            if (pendingPlayRequest) {
                pendingPlayRequest = false
                startPlayback(existing)
            }
            return
        }
        if (controllerFuture != null) return

        val sessionToken = SessionToken(
            context,
            ComponentName(context, RadioPlaybackService::class.java),
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future

        scope.launch {
            runCatching { future.await() }
                .onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    syncState()
                    pendingAudioProfile?.let { profile ->
                        pendingAudioProfile = null
                        applyAudioProfile(profile)
                    }
                    if (pendingPlayRequest) {
                        pendingPlayRequest = false
                        startPlayback(mediaController)
                    }
                }
                .onFailure {
                    // Reset future so subsequent connect/play attempts can recover cleanly
                    controllerFuture = null
                    controller = null
                    _state.value = _state.value.copy(isConnected = false)
                }
        }
    }

    fun togglePlayPause() {
        val c = controller
        if (c == null) {
            pendingPlayRequest = true
            connect(autoPlayIfRequested = true)
            return
        }
        if (c.isPlaying || (c.playWhenReady && c.playbackState == Player.STATE_BUFFERING)) {
            pendingPlayRequest = false
            c.pause()
        } else {
            startPlayback(c)
        }
    }

    fun play() {
        val c = controller
        if (c == null) {
            pendingPlayRequest = true
            connect(autoPlayIfRequested = true)
            return
        }
        startPlayback(c)
    }

    private fun startPlayback(c: MediaController) {
        if (!c.isPlaying) {
            if (c.playbackState == Player.STATE_IDLE || c.playbackState == Player.STATE_ENDED) {
                c.prepare()
            }
            c.play()
        }
    }

    fun reconnect() {
        val c = controller ?: run {
            connect(autoPlayIfRequested = true)
            return
        }
        c.sendCustomCommand(
            SessionCommand(RadioServiceCommands.ACTION_RECONNECT, Bundle.EMPTY),
            Bundle.EMPTY,
        )
    }

    fun applyStreamPreference(preference: StreamPreference) {
        val c = controller ?: return
        val args = Bundle().apply {
            putString(RadioServiceCommands.EXTRA_STREAM_PREF, preference.name)
        }
        c.sendCustomCommand(
            SessionCommand(RadioServiceCommands.ACTION_SET_STREAM_PREF, Bundle.EMPTY),
            args,
        )
    }

    fun applyAudioProfile(profile: AudioProfile) {
        val c = controller
        if (c == null) {
            pendingAudioProfile = profile
            return
        }
        val args = Bundle().apply {
            putString(RadioServiceCommands.EXTRA_AUDIO_PROFILE, profile.name)
        }
        c.sendCustomCommand(
            SessionCommand(RadioServiceCommands.ACTION_SET_AUDIO_PROFILE, Bundle.EMPTY),
            args,
        )
    }

    fun setSleepTimerMinutes(minutes: Int) {
        val c = controller ?: return
        val args = Bundle().apply {
            putInt(RadioServiceCommands.EXTRA_SLEEP_MINUTES, minutes)
        }
        c.sendCustomCommand(
            SessionCommand(RadioServiceCommands.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY),
            args,
        )
    }

    fun setSleepTimerEndOfTrack() {
        setSleepTimerMinutes(RadioServiceCommands.SLEEP_END_OF_TRACK)
    }

    fun cancelSleepTimer() {
        val c = controller ?: return
        c.sendCustomCommand(
            SessionCommand(RadioServiceCommands.ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY),
            Bundle.EMPTY,
        )
    }

    private fun syncState() {
        val c = controller ?: return
        val playbackState = c.playbackState
        _state.value = PlayerConnectionState(
            isConnected = true,
            isPlaying = c.isPlaying,
            isBuffering = c.playWhenReady && playbackState == Player.STATE_BUFFERING,
            hasError = c.playerError != null,
        )
    }

    fun release() {
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
