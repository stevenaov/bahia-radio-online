package com.bahiaradio.online.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveDjTransitionTrackerTest {

    @Test
    fun `does not notify on initial poll when DJ is already live`() {
        val tracker = LiveDjTransitionTracker(absencePollsBeforeReset = 3)
        assertNull(tracker.onPolledDjName("DJ Carlos"))
        assertNull(tracker.onPolledDjName("DJ Carlos"))
    }

    @Test
    fun `notifies when booth transitions from empty to live DJ`() {
        val tracker = LiveDjTransitionTracker(absencePollsBeforeReset = 3)
        assertNull(tracker.onPolledDjName(""))
        assertEquals("María López", tracker.onPolledDjName("  María López  "))
        assertNull(tracker.onPolledDjName("maría lópez"))
    }

    @Test
    fun `notifies immediately when a different DJ takes over`() {
        val tracker = LiveDjTransitionTracker(absencePollsBeforeReset = 3)
        assertNull(tracker.onPolledDjName("DJ Carlos"))
        assertEquals("DJ Sofía", tracker.onPolledDjName("DJ Sofía"))
    }

    @Test
    fun `ignores brief API hiccups but notifies again after sustained absence`() {
        val tracker = LiveDjTransitionTracker(absencePollsBeforeReset = 3)
        assertNull(tracker.onPolledDjName(""))
        assertEquals("DJ Carlos", tracker.onPolledDjName("DJ Carlos"))

        // Two empty polls = brief hiccup, should not re-notify same DJ
        assertNull(tracker.onPolledDjName(""))
        assertNull(tracker.onPolledDjName(""))
        assertNull(tracker.onPolledDjName("DJ Carlos"))

        // Three consecutive empty polls = DJ actually left
        assertNull(tracker.onPolledDjName(""))
        assertNull(tracker.onPolledDjName(""))
        assertNull(tracker.onPolledDjName(""))

        // Returns later -> notifies cleanly
        assertEquals("DJ Carlos", tracker.onPolledDjName("DJ Carlos"))
    }
}
