package com.bahiaradio.online.player

import com.bahiaradio.online.data.AudioProfile
import com.bahiaradio.online.data.StationConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioProfileAndMetadataTest {

    @Test
    fun clearVoiceBoostsMidFrequenciesAndTrimsBass() {
        assertTrue(AudioProfileManager.targetMillibelsFor(AudioProfile.CLEAR_VOICE, 100) < 0)
        assertTrue(AudioProfileManager.targetMillibelsFor(AudioProfile.CLEAR_VOICE, 2000) > 0)
        assertEquals(0, AudioProfileManager.targetMillibelsFor(AudioProfile.NORMAL, 1000))
    }

    @Test
    fun liveDjPreservesSongArtistInNotificationDisplay() {
        assertEquals(
            "En vivo: DJ Carlos • David Bisbal",
            LiveMetadataForwardingPlayer.buildDisplayArtist("David Bisbal", "DJ Carlos"),
        )
        assertEquals(
            "En vivo: DJ Carlos",
            LiveMetadataForwardingPlayer.buildDisplayArtist(StationConfig.STATION_NAME, "DJ Carlos"),
        )
        assertEquals(
            "David Bisbal",
            LiveMetadataForwardingPlayer.buildDisplayArtist("David Bisbal", ""),
        )
    }

    @Test
    fun sleepTimerTracksSelectedPresetIndependentlyOfRemainingSeconds() {
        val status = SleepTimerStatus(
            mode = SleepTimerMode.COUNTDOWN,
            remainingSeconds = 14 * 60 + 30,
            selectedPresetMinutes = 30,
        )
        assertEquals(30, status.selectedPresetMinutes)
        assertEquals("14:30", status.formattedBadge())
    }
}
