package com.example.nodist.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockAttemptDebouncerTest {

    @Test
    fun `suppresses duplicate events within 5000ms window per package`() {
        val debouncer = BlockAttemptDebouncer(windowMillis = 5_000L)

        assertTrue(debouncer.shouldRecord("com.instagram.android", 10_000L))
        assertFalse(debouncer.shouldRecord("com.instagram.android", 10_500L))
        assertFalse(debouncer.shouldRecord("com.instagram.android", 14_999L))
        assertTrue(debouncer.shouldRecord("com.instagram.android", 15_000L))
    }

    @Test
    fun `tracks debounce windows independently per package`() {
        val debouncer = BlockAttemptDebouncer(windowMillis = 5_000L)

        assertTrue(debouncer.shouldRecord("com.instagram.android", 10_000L))
        assertTrue(debouncer.shouldRecord("com.zhiliaoapp.musically", 10_500L))
        assertFalse(debouncer.shouldRecord("com.instagram.android", 12_000L))
        assertFalse(debouncer.shouldRecord("com.zhiliaoapp.musically", 12_000L))
    }
}
