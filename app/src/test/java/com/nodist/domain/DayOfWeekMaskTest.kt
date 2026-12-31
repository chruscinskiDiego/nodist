package com.nodist.domain

import com.nodist.domain.model.WeekdayMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class DayOfWeekMaskTest {

    @Test
    fun `standard preset masks match SPEC 03 bit values`() {
        assertEquals(62, WeekdayMask.WEEKDAYS)
        assertEquals(65, WeekdayMask.WEEKEND)
        assertEquals(127, WeekdayMask.ALL_DAYS)
    }

    @Test
    fun `java time DayOfWeek maps to exact SPEC 03 bit flags`() {
        assertEquals(1, WeekdayMask.bitFor(DayOfWeek.SUNDAY))
        assertEquals(2, WeekdayMask.bitFor(DayOfWeek.MONDAY))
        assertEquals(4, WeekdayMask.bitFor(DayOfWeek.TUESDAY))
        assertEquals(8, WeekdayMask.bitFor(DayOfWeek.WEDNESDAY))
        assertEquals(16, WeekdayMask.bitFor(DayOfWeek.THURSDAY))
        assertEquals(32, WeekdayMask.bitFor(DayOfWeek.FRIDAY))
        assertEquals(64, WeekdayMask.bitFor(DayOfWeek.SATURDAY))
    }

    @Test
    fun `mask validity enforces 1 to 127 boundaries`() {
        assertFalse(WeekdayMask(0).isValid())
        assertFalse(WeekdayMask(-1).isValid())
        assertFalse(WeekdayMask(128).isValid())
        assertTrue(WeekdayMask(1).isValid())
        assertTrue(WeekdayMask(127).isValid())
    }

    @Test
    fun `withDay toggles individual day without affecting others`() {
        val initial = WeekdayMask.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)
        val added = initial.withDay(DayOfWeek.SUNDAY, true)
        assertTrue(added.contains(DayOfWeek.SUNDAY))
        assertTrue(added.contains(DayOfWeek.MONDAY))
        assertTrue(added.contains(DayOfWeek.FRIDAY))

        val removed = added.withDay(DayOfWeek.MONDAY, false)
        assertFalse(removed.contains(DayOfWeek.MONDAY))
        assertTrue(removed.contains(DayOfWeek.SUNDAY))
        assertTrue(removed.contains(DayOfWeek.FRIDAY))
    }
}
