package com.bahiaradio.online.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DeepLinkRouterTest {

    @Test
    fun verifiedLiveLinksTriggerAutoPlayLive() {
        assertEquals(
            DeepLinkAction.OpenAndPlayLive,
            DeepLinkRouter.parse("https://stevenaov.github.io/bahia-radio-online"),
        )
        assertEquals(
            DeepLinkAction.OpenAndPlayLive,
            DeepLinkRouter.parse("https://stevenaov.github.io/bahia-radio-online/"),
        )
        assertEquals(
            DeepLinkAction.OpenAndPlayLive,
            DeepLinkRouter.parse("https://stevenaov.github.io/bahia-radio-online/envivo"),
        )
        assertEquals(
            DeepLinkAction.OpenAndPlayLive,
            DeepLinkRouter.parse("https://stevenaov.github.io/bahia-radio-online/envivo/"),
        )
    }

    @Test
    fun requestLinksOpenSongRequestWithOptionalQuery() {
        assertEquals(
            DeepLinkAction.OpenSongRequest(prefillQuery = null),
            DeepLinkRouter.parse("https://stevenaov.github.io/bahia-radio-online/pedir"),
        )
        assertEquals(
            DeepLinkAction.OpenSongRequest(prefillQuery = "David Bisbal"),
            DeepLinkRouter.parse("https://stevenaov.github.io/bahia-radio-online/pedir?q=David+Bisbal"),
        )
    }

    @Test
    fun stationAndCustomSchemeLinksRouteCleanly() {
        assertEquals(
            DeepLinkAction.OpenStationTab,
            DeepLinkRouter.parse("https://stevenaov.github.io/bahia-radio-online/programacion"),
        )
        assertEquals(
            DeepLinkAction.OpenAndPlayLive,
            DeepLinkRouter.parse("bahiaradio://envivo"),
        )
        assertEquals(
            DeepLinkAction.OpenSongRequest(prefillQuery = "Lucero"),
            DeepLinkRouter.parse("bahiaradio://pedir?q=Lucero"),
        )
    }

    @Test
    fun ignoresUnrelatedHostsAndInvalidUrls() {
        assertEquals(DeepLinkAction.None, DeepLinkRouter.parse("https://example.com/bahia-radio-online/envivo"))
        assertEquals(DeepLinkAction.None, DeepLinkRouter.parse("https://stevenaov.github.io/otro-repo"))
        assertEquals(DeepLinkAction.None, DeepLinkRouter.parse(null))
        assertEquals(DeepLinkAction.None, DeepLinkRouter.parse("   "))
    }
}
