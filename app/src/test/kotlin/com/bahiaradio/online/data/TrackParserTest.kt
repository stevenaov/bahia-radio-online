package com.bahiaradio.online.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TrackParserTest {

    @Test
    fun parsesStandardArtistAndTitle() {
        val parsed = TrackParser.parse("Amaia Montero - Quiero Ser")
        assertNotNull(parsed)
        assertEquals("Amaia Montero", parsed!!.artist)
        assertEquals("Quiero Ser", parsed.title)
    }

    @Test
    fun stripsVevoChannelPrefixFromThreeSegmentTitle() {
        val parsed = TrackParser.parse("SebastianYatraVEVO - Sebastián Yatra - No Hay Nadie Más")
        assertNotNull(parsed)
        assertEquals("Sebastián Yatra", parsed!!.artist)
        assertEquals("No Hay Nadie Más", parsed.title)
    }

    @Test
    fun cleansHtmlEntitiesAndNoiseSuffixes() {
        val parsed = TrackParser.parse("Jencarlos Canela - Salvame (Official Video) &amp; Letra")
        assertNotNull(parsed)
        assertEquals("Jencarlos Canela", parsed!!.artist)
        assertEquals("Salvame &", parsed.title)
    }

    @Test
    fun returnsNullOnBlankInput() {
        assertNull(TrackParser.parse("   "))
    }
}
