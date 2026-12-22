package com.bahiaradio.online.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DeepLinkRouterTest {

    @Test
    fun verifiedLiveLinksTriggerAutoPlayLive() {
        assertEquals(
            DeepLinkAction.OpenAndPlayLive,
            DeepLinkRouter.parse("https://bahiaradio-online.github.io"),
        )
        assertEquals(
            DeepLinkAction.OpenAndPlayLive,
            DeepLinkRouter.parse("https://bahiaradio-online.github.io/"),
        )
        assertEquals(
            DeepLinkAction.OpenAndPlayLive,
            DeepLinkRouter.parse("https://bahiaradio-online.github.io/envivo"),
        )
        assertEquals(
            DeepLinkAction.OpenAndPlayLive,
            DeepLinkRouter.parse("https://bahiaradio-online.github.io/bahia-radio-online/envivo"),
        )
    }

    @Test
    fun requestLinksOpenSongRequestWithOptionalQuery() {
        assertEquals(
            DeepLinkAction.OpenSongRequest(prefillQuery = null),
            DeepLinkRouter.parse("https://bahiaradio-online.github.io/pedir"),
        )
        assertEquals(
            DeepLinkAction.OpenSongRequest(prefillQuery = "David Bisbal"),
            DeepLinkRouter.parse("https://bahiaradio-online.github.io/pedir?q=David+Bisbal"),
        )
    }

    @Test
    fun stationAndCustomSchemeLinksRouteCleanly() {
        assertEquals(
            DeepLinkAction.OpenStationTab,
            DeepLinkRouter.parse("https://bahiaradio-online.github.io/programacion"),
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
        assertEquals(DeepLinkAction.None, DeepLinkRouter.parse("https://example.com/envivo"))
        assertEquals(DeepLinkAction.None, DeepLinkRouter.parse("https://stevenaov.github.io/bahia-radio-online/envivo"))
        assertEquals(DeepLinkAction.None, DeepLinkRouter.parse(null))
        assertEquals(DeepLinkAction.None, DeepLinkRouter.parse("   "))
    }
}
