package com.bahiaradio.online.player

import com.bahiaradio.online.data.StreamPreference
import com.bahiaradio.online.data.StreamSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamFallbackManagerTest {

    @Test
    fun autoModeFallsBackFromDirectToHlsToHttpsMp3() {
        val manager = StreamFallbackManager(StreamPreference.AUTO)
        assertEquals(StreamSource.DIRECT, manager.currentSource)
        assertEquals(StreamSource.HLS, manager.advanceFallback())
        assertEquals(StreamSource.HTTPS_MP3, manager.advanceFallback())
        assertNull(manager.advanceFallback())
    }

    @Test
    fun hlsOnlyStartsOnHlsAndFallsBackToHttpsMp3() {
        val manager = StreamFallbackManager(StreamPreference.HLS_ONLY)
        assertEquals(StreamSource.HLS, manager.currentSource)
        assertEquals(StreamSource.HTTPS_MP3, manager.advanceFallback())
        assertNull(manager.advanceFallback())
    }
}
