package com.nodist.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockDebounceTrackerTest {

    @Test
    fun `suppresses duplicate block events within 5000ms window for same package`() {
        val tracker = BlockDebounceTracker(windowMillis = 5_000L)

        assertTrue(tracker.shouldRecord("com.instagram.android", 10_000L))
        assertFalse(tracker.shouldRecord("com.instagram.android", 10_500L))
        assertFalse(tracker.shouldRecord("com.instagram.android", 14_999L))
        assertTrue(tracker.shouldRecord("com.instagram.android", 15_000L))
    }

    @Test
    fun `tracks debounce windows independently per package`() {
        val tracker = BlockDebounceTracker(windowMillis = 5_000L)

        assertTrue(tracker.shouldRecord("com.instagram.android", 10_000L))
        assertTrue(tracker.shouldRecord("com.zhiliaoapp.musically", 10_500L))
        assertFalse(tracker.shouldRecord("com.instagram.android", 12_000L))
        assertFalse(tracker.shouldRecord("com.zhiliaoapp.musically", 12_000L))
    }
}
