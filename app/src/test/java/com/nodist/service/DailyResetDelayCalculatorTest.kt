package com.nodist.service

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.ZoneOffset
import java.time.ZonedDateTime

class DailyResetDelayCalculatorTest {

    private val zone = ZoneOffset.UTC

    @Test
    fun `at 23h50 schedules 15 minutes ahead for next day 00h05`() {
        val now = ZonedDateTime.of(2026, 12, 31, 23, 50, 0, 0, zone)
        val delayMs = DailyResetScheduler.computeInitialDelayMillis(now)
        assertEquals(Duration.ofMinutes(15).toMillis(), delayMs)
    }

    @Test
    fun `at 00h02 schedules 3 minutes ahead for same day 00h05`() {
        val now = ZonedDateTime.of(2026, 12, 31, 0, 2, 0, 0, zone)
        val delayMs = DailyResetScheduler.computeInitialDelayMillis(now)
        assertEquals(Duration.ofMinutes(3).toMillis(), delayMs)
    }

    @Test
    fun `at exact 00h05 schedules 24 hours ahead for next day 00h05`() {
        val now = ZonedDateTime.of(2026, 12, 31, 0, 5, 0, 0, zone)
        val delayMs = DailyResetScheduler.computeInitialDelayMillis(now)
        assertEquals(Duration.ofHours(24).toMillis(), delayMs)
    }
}
