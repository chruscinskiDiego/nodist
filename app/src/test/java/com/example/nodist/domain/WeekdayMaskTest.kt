package com.example.nodist.domain

import com.example.nodist.domain.model.WeekdayMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class WeekdayMaskTest {

    @Test
    fun `mask validity enforces 1 to 127 boundaries`() {
        assertFalse(WeekdayMask(0).isValid())
        assertFalse(WeekdayMask(-1).isValid())
        assertFalse(WeekdayMask(128).isValid())
        assertTrue(WeekdayMask(1).isValid())
        assertTrue(WeekdayMask(127).isValid())
    }

    @Test
    fun `all seven days map to distinct bits`() {
        val allDays = WeekdayMask.of(
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
        )
        assertEquals(127, allDays.bits)
        DayOfWeek.entries.forEach { day ->
            assertTrue(allDays.contains(day))
        }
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
