package com.nodist.data.system

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageSessionCalculatorTest {

    private val pkg = "com.instagram.android"
    private val windowStart = 0L
    private val windowEnd = 60L * 60_000L // 1 hour

    @Test
    fun `simple RESUMED to PAUSED session calculates exact minutes`() {
        val events = listOf(
            RawUsageEvent(pkg, "MainActivity", 10_000L, UsageEventType.RESUMED),
            RawUsageEvent(pkg, "MainActivity", 10_000L + 5L * 60_000L, UsageEventType.PAUSED)
        )

        val result = UsageSessionCalculator.calculateUsageMinutes(
            events = events,
            targetPackages = setOf(pkg),
            windowStartMillis = windowStart,
            windowEndMillis = windowEnd
        )

        assertEquals(5, result[pkg])
    }

    @Test
    fun `internal Activity switch A resumed, B resumed, A paused, B paused does not drop or double count`() {
        val events = listOf(
            RawUsageEvent(pkg, "ActivityA", 0L, UsageEventType.RESUMED),
            RawUsageEvent(pkg, "ActivityB", 2L * 60_000L, UsageEventType.RESUMED),
            // ActivityA pausing after ActivityB resumed must be ignored
            RawUsageEvent(pkg, "ActivityA", 2L * 60_000L + 500L, UsageEventType.PAUSED),
            RawUsageEvent(pkg, "ActivityB", 7L * 60_000L, UsageEventType.PAUSED)
        )

        val result = UsageSessionCalculator.calculateUsageMinutes(
            events = events,
            targetPackages = setOf(pkg),
            windowStartMillis = windowStart,
            windowEndMillis = windowEnd
        )

        assertEquals(7, result[pkg])
    }

    @Test
    fun `open RESUMED session at end of window counts up to endMillis`() {
        val events = listOf(
            RawUsageEvent(pkg, "MainActivity", 50L * 60_000L, UsageEventType.RESUMED)
        )

        val result = UsageSessionCalculator.calculateUsageMinutes(
            events = events,
            targetPackages = setOf(pkg),
            windowStartMillis = windowStart,
            windowEndMillis = windowEnd,
            closeOpenSessionsAtMillis = windowEnd
        )

        assertEquals(10, result[pkg])
    }

    @Test
    fun `orphan PAUSED without prior RESUMED is ignored`() {
        val events = listOf(
            RawUsageEvent(pkg, "MainActivity", 5L * 60_000L, UsageEventType.PAUSED),
            RawUsageEvent(pkg, "MainActivity", 10L * 60_000L, UsageEventType.STOPPED)
        )

        val result = UsageSessionCalculator.calculateUsageMinutes(
            events = events,
            targetPackages = setOf(pkg),
            windowStartMillis = windowStart,
            windowEndMillis = windowEnd
        )

        assertEquals(0, result[pkg])
    }

    @Test
    fun `SCREEN_OFF closes all open sessions immediately`() {
        val otherPkg = "com.zhiliaoapp.musically"
        val events = listOf(
            RawUsageEvent(pkg, "MainActivity", 1L * 60_000L, UsageEventType.RESUMED),
            RawUsageEvent(otherPkg, "FeedActivity", 2L * 60_000L, UsageEventType.RESUMED),
            RawUsageEvent(null, null, 5L * 60_000L, UsageEventType.SCREEN_OFF)
        )

        val result = UsageSessionCalculator.calculateUsageMinutes(
            events = events,
            targetPackages = setOf(pkg, otherPkg),
            windowStartMillis = windowStart,
            windowEndMillis = windowEnd
        )

        assertEquals(4, result[pkg])
        assertEquals(3, result[otherPkg])
    }

    @Test
    fun `truncates milliseconds to whole minutes (59_999ms = 0 min, 60_000ms = 1 min) and ignores negative jumps`() {
        val underOneMin = listOf(
            RawUsageEvent(pkg, "MainActivity", 1_000L, UsageEventType.RESUMED),
            RawUsageEvent(pkg, "MainActivity", 60_999L, UsageEventType.PAUSED)
        )
        assertEquals(
            0,
            UsageSessionCalculator.calculateUsageMinutes(
                events = underOneMin,
                targetPackages = setOf(pkg),
                windowStartMillis = windowStart,
                windowEndMillis = windowEnd
            )[pkg]
        )

        val exactOneMin = listOf(
            RawUsageEvent(pkg, "MainActivity", 1_000L, UsageEventType.RESUMED),
            RawUsageEvent(pkg, "MainActivity", 61_000L, UsageEventType.PAUSED)
        )
        assertEquals(
            1,
            UsageSessionCalculator.calculateUsageMinutes(
                events = exactOneMin,
                targetPackages = setOf(pkg),
                windowStartMillis = windowStart,
                windowEndMillis = windowEnd
            )[pkg]
        )

        val negativeJump = listOf(
            RawUsageEvent(pkg, "MainActivity", 10L * 60_000L, UsageEventType.RESUMED),
            RawUsageEvent(pkg, "MainActivity", 5L * 60_000L, UsageEventType.PAUSED)
        )
        assertEquals(
            0,
            UsageSessionCalculator.calculateUsageMinutes(
                events = negativeJump,
                targetPackages = setOf(pkg),
                windowStartMillis = windowStart,
                windowEndMillis = windowEnd
            )[pkg]
        )
    }
}
