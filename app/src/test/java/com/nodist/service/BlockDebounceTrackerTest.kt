package com.nodist.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockDebounceTrackerTest {

    @Test
    fun `suppresses duplicate block events within 5000ms window and allows at exact 5000ms boundary`() {
        var now = 0L
        val tracker = BlockDebounceTracker(
            windowMillis = 5_000L,
            nowMillis = { now }
        )

        now = 0L
        assertTrue(tracker.shouldRecord("com.instagram.android"))

        now = 2_000L
        assertFalse(tracker.shouldRecord("com.instagram.android"))

        now = 4_999L
        assertFalse(tracker.shouldRecord("com.instagram.android"))

        // Suppressed events must NOT extend the original 5s window
        now = 5_000L
        assertTrue(tracker.shouldRecord("com.instagram.android"))
    }

    @Test
    fun `tracks debounce windows independently per package`() {
        var now = 0L
        val tracker = BlockDebounceTracker(
            windowMillis = 5_000L,
            nowMillis = { now }
        )

        now = 0L
        assertTrue(tracker.shouldRecord("com.instagram.android"))

        now = 1_000L
        assertTrue(tracker.shouldRecord("com.zhiliaoapp.musically"))

        now = 2_000L
        assertFalse(tracker.shouldRecord("com.instagram.android"))
        assertFalse(tracker.shouldRecord("com.zhiliaoapp.musically"))
    }
}
