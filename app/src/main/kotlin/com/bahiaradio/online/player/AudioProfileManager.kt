package com.bahiaradio.online.player

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.media.audiofx.Equalizer
import com.bahiaradio.online.data.AudioProfile

/**
 * Applies gentle, safe EQ profiles over ExoPlayer's active audio session
 * without crashing on devices that restrict audio effects.
 */
class AudioProfileManager {

    private var equalizer: Equalizer? = null
    private var attachedSessionId: Int = 0
    private var currentProfile: AudioProfile = AudioProfile.NORMAL

    fun attachToSession(audioSessionId: Int, profile: AudioProfile = currentProfile) {
        currentProfile = profile
        if (audioSessionId <= 0) return

        if (attachedSessionId != audioSessionId) {
            release()
            attachedSessionId = audioSessionId
        }

        applyProfile(profile)
    }

    fun applyProfile(profile: AudioProfile) {
        currentProfile = profile
        if (profile == AudioProfile.NORMAL) {
            runCatching { equalizer?.enabled = false }
            return
        }

        val sessionId = attachedSessionId
        if (sessionId <= 0) return

        runCatching {
            val eq = equalizer ?: Equalizer(0, sessionId).also { equalizer = it }
            val bandCount = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            if (bandCount <= 0 || range.size < 2) return
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()

            for (bandIdx in 0 until bandCount) {
                val band = bandIdx.toShort()
                val centerHz = eq.getCenterFreq(band) / 1000 // milliHz -> Hz
                val desiredMb = targetMillibelsFor(profile, centerHz)
                val clamped = desiredMb.coerceIn(minLevel, maxLevel).toShort()
                eq.setBandLevel(band, clamped)
            }
            eq.enabled = true
        }.onFailure {
            release()
        }
    }

    fun release() {
        runCatching {
            equalizer?.enabled = false
            equalizer?.release()
        }
        equalizer = null
        attachedSessionId = 0
    }

    companion object {
        fun targetMillibelsFor(profile: AudioProfile, centerFreqHz: Int): Int {
            return when (profile) {
                AudioProfile.NORMAL -> 0

                // Boosts vocal intelligibility (1 kHz - 4 kHz), trims boomy low bass
                AudioProfile.CLEAR_VOICE -> when {
                    centerFreqHz < 160 -> -250
                    centerFreqHz < 450 -> -100
                    centerFreqHz < 1500 -> 200
                    centerFreqHz < 4500 -> 350
                    else -> 100
                }

                // Warm low-end lift with smooth highs
                AudioProfile.SOFT_BASS -> when {
                    centerFreqHz < 160 -> 320
                    centerFreqHz < 450 -> 180
                    centerFreqHz < 1500 -> 0
                    centerFreqHz < 4500 -> 80
                    else -> -60
                }

                // Relaxed curve for late-night low-volume listening
                AudioProfile.NIGHT_MODE -> when {
                    centerFreqHz < 160 -> -200
                    centerFreqHz < 450 -> -50
                    centerFreqHz < 2000 -> 120
                    centerFreqHz < 5000 -> -80
                    else -> -250
                }
            }
        }

        fun buildSystemEqualizerIntent(context: Context, audioSessionId: Int): Intent? {
            if (audioSessionId <= 0) return null
            val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, audioSessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            }
            val resolved = context.packageManager.resolveActivity(intent, 0)
            return if (resolved != null) intent else null
        }
    }
}
