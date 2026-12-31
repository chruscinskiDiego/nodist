package com.nodist.domain

import com.nodist.domain.evaluator.DefaultRuleEvaluator
import com.nodist.domain.evaluator.RuleEvaluator
import com.nodist.domain.model.BlockDecision
import com.nodist.domain.model.BlockReason
import com.nodist.domain.model.BlockSchedule
import com.nodist.domain.model.ManagedApp
import com.nodist.domain.model.WeekdayMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class RuleEvaluatorTest {

    private val evaluator: RuleEvaluator = DefaultRuleEvaluator()

    private fun managedApp(
        enabled: Boolean = true,
        dailyLimit: Int? = null,
        schedules: List<BlockSchedule> = emptyList()
    ) = ManagedApp(
        packageName = "com.instagram.android",
        appName = "Instagram",
        isMonitoringEnabled = enabled,
        dailyLimitMinutes = dailyLimit,
        schedules = schedules
    )

    @Test
    fun `app without rules returns Allowed`() {
        val result = evaluator.evaluate(
            dailyLimitMinutes = null,
            usedMinutesToday = 120,
            schedules = emptyList(),
            currentMinuteOfDay = 600,
            currentDayOfWeek = WeekdayMask.MONDAY,
            previousDayOfWeek = WeekdayMask.SUNDAY
        )
        assertEquals(BlockDecision.Allowed, result)
    }

    @Test
    fun `disabled monitoring always allows access`() {
        val app = managedApp(
            enabled = false,
            dailyLimit = 10,
            schedules = listOf(
                BlockSchedule(1, 0, 1439, WeekdayMask(WeekdayMask.ALL_DAYS), isEnabled = true)
            )
        )
        val result = evaluator.evaluate(app, usedMinutesToday = 999, DayOfWeek.MONDAY, 600)
        assertEquals(BlockDecision.Allowed, result)
    }

    @Test
    fun `daily limit allows below limit and blocks at or above limit`() {
        val app = managedApp(dailyLimit = 30)

        assertEquals(
            BlockDecision.Allowed,
            evaluator.evaluate(app, usedMinutesToday = 29, DayOfWeek.TUESDAY, 600)
        )
        assertEquals(
            BlockDecision.Blocked(reason = BlockReason.DAILY_LIMIT, limitMinutes = 30),
            evaluator.evaluate(app, usedMinutesToday = 30, DayOfWeek.TUESDAY, 600)
        )
        assertEquals(
            BlockDecision.Blocked(reason = BlockReason.DAILY_LIMIT, limitMinutes = 30),
            evaluator.evaluate(app, usedMinutesToday = 45, DayOfWeek.TUESDAY, 600)
        )
    }

    @Test
    fun `same-day schedule 08h to 18h blocks inside interval on active weekdays only`() {
        val workHours = BlockSchedule(
            id = 1,
            startMinuteOfDay = 8 * 60,
            endMinuteOfDay = 18 * 60,
            daysOfWeek = WeekdayMask(WeekdayMask.WEEKDAYS),
            isEnabled = true
        )
        val app = managedApp(schedules = listOf(workHours))

        assertEquals(
            BlockDecision.Blocked(reason = BlockReason.SCHEDULE, unblockMinuteOfDay = 18 * 60),
            evaluator.evaluate(app, usedMinutesToday = 0, DayOfWeek.WEDNESDAY, 10 * 60 + 30)
        )
        assertTrue(
            evaluator.isScheduleActive(
                workHours,
                currentMinuteOfDay = 8 * 60,
                currentDayOfWeek = WeekdayMask.MONDAY,
                previousDayOfWeek = WeekdayMask.SUNDAY
            )
        )
        assertFalse(
            evaluator.isScheduleActive(
                workHours,
                currentMinuteOfDay = 18 * 60,
                currentDayOfWeek = WeekdayMask.MONDAY,
                previousDayOfWeek = WeekdayMask.SUNDAY
            )
        )
        assertEquals(
            BlockDecision.Allowed,
            evaluator.evaluate(app, usedMinutesToday = 0, DayOfWeek.SATURDAY, 10 * 60 + 30)
        )
    }

    @Test
    fun `overnight schedule 22h to 07h blocks at 23h30 and 02h00 and allows at 07h00`() {
        val fridayNight = BlockSchedule(
            id = 2,
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
            daysOfWeek = WeekdayMask.of(DayOfWeek.FRIDAY),
            isEnabled = true
        )

        // Friday 23:30 -> blocked until 07:00
        assertEquals(
            BlockDecision.Blocked(reason = BlockReason.SCHEDULE, unblockMinuteOfDay = 7 * 60),
            evaluator.evaluate(
                dailyLimitMinutes = null,
                usedMinutesToday = 0,
                schedules = listOf(fridayNight),
                currentMinuteOfDay = 23 * 60 + 30,
                currentDayOfWeek = WeekdayMask.FRIDAY,
                previousDayOfWeek = WeekdayMask.THURSDAY
            )
        )
        // Saturday 02:00 -> blocked until 07:00 (previous day Friday was active)
        assertEquals(
            BlockDecision.Blocked(reason = BlockReason.SCHEDULE, unblockMinuteOfDay = 7 * 60),
            evaluator.evaluate(
                dailyLimitMinutes = null,
                usedMinutesToday = 0,
                schedules = listOf(fridayNight),
                currentMinuteOfDay = 2 * 60,
                currentDayOfWeek = WeekdayMask.SATURDAY,
                previousDayOfWeek = WeekdayMask.FRIDAY
            )
        )
        // Saturday 07:00 -> exact release boundary, Allowed
        assertEquals(
            BlockDecision.Allowed,
            evaluator.evaluate(
                dailyLimitMinutes = null,
                usedMinutesToday = 0,
                schedules = listOf(fridayNight),
                currentMinuteOfDay = 7 * 60,
                currentDayOfWeek = WeekdayMask.SATURDAY,
                previousDayOfWeek = WeekdayMask.FRIDAY
            )
        )
        // Friday 02:00 -> Allowed (Thursday was not active)
        assertEquals(
            BlockDecision.Allowed,
            evaluator.evaluate(
                dailyLimitMinutes = null,
                usedMinutesToday = 0,
                schedules = listOf(fridayNight),
                currentMinuteOfDay = 2 * 60,
                currentDayOfWeek = WeekdayMask.FRIDAY,
                previousDayOfWeek = WeekdayMask.THURSDAY
            )
        )
    }

    @Test
    fun `overnight schedule crossing weekend boundary Saturday to Sunday works`() {
        val saturdayNight = BlockSchedule(
            id = 3,
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
            daysOfWeek = WeekdayMask.of(DayOfWeek.SATURDAY),
            isEnabled = true
        )
        assertTrue(
            evaluator.isScheduleActive(
                saturdayNight,
                currentMinuteOfDay = 2 * 60,
                currentDayOfWeek = WeekdayMask.SUNDAY,
                previousDayOfWeek = WeekdayMask.SATURDAY
            )
        )
        assertFalse(
            evaluator.isScheduleActive(
                saturdayNight,
                currentMinuteOfDay = 7 * 60,
                currentDayOfWeek = WeekdayMask.SUNDAY,
                previousDayOfWeek = WeekdayMask.SATURDAY
            )
        )
    }

    @Test
    fun `disabled schedule does not block`() {
        val disabled = BlockSchedule(
            id = 4,
            startMinuteOfDay = 8 * 60,
            endMinuteOfDay = 18 * 60,
            daysOfWeek = WeekdayMask(WeekdayMask.ALL_DAYS),
            isEnabled = false
        )
        val app = managedApp(schedules = listOf(disabled))
        assertEquals(
            BlockDecision.Allowed,
            evaluator.evaluate(app, usedMinutesToday = 0, DayOfWeek.WEDNESDAY, 10 * 60)
        )
    }

    @Test
    fun `overlapping active schedules return furthest unblock minute`() {
        val shortRule = BlockSchedule(1, 8 * 60, 12 * 60, WeekdayMask(WeekdayMask.ALL_DAYS), true)
        val longRule = BlockSchedule(2, 10 * 60, 18 * 60, WeekdayMask(WeekdayMask.ALL_DAYS), true)
        val app = managedApp(schedules = listOf(shortRule, longRule))

        val result = evaluator.evaluate(app, usedMinutesToday = 0, DayOfWeek.MONDAY, 11 * 60)
        assertEquals(
            BlockDecision.Blocked(reason = BlockReason.SCHEDULE, unblockMinuteOfDay = 18 * 60),
            result
        )
    }

    @Test
    fun `simultaneous daily limit and schedule violation prioritizes DAILY_LIMIT`() {
        val activeSchedule = BlockSchedule(
            id = 1,
            startMinuteOfDay = 8 * 60,
            endMinuteOfDay = 18 * 60,
            daysOfWeek = WeekdayMask(WeekdayMask.ALL_DAYS),
            isEnabled = true
        )
        val app = managedApp(dailyLimit = 30, schedules = listOf(activeSchedule))

        val result = evaluator.evaluate(app, usedMinutesToday = 35, DayOfWeek.MONDAY, 10 * 60)
        assertEquals(
            BlockDecision.Blocked(reason = BlockReason.DAILY_LIMIT, limitMinutes = 30),
            result
        )
    }

    @Test
    fun `same-day schedule exact boundaries 07h59, 08h00, 17h59, 18h00`() {
        val workHours = BlockSchedule(
            id = 10,
            startMinuteOfDay = 8 * 60,
            endMinuteOfDay = 18 * 60,
            daysOfWeek = WeekdayMask(WeekdayMask.WEEKDAYS),
            isEnabled = true
        )
        val app = managedApp(schedules = listOf(workHours))

        assertEquals(BlockDecision.Allowed, evaluator.evaluate(app, 0, DayOfWeek.MONDAY, 7 * 60 + 59))
        assertEquals(
            BlockDecision.Blocked(BlockReason.SCHEDULE, unblockMinuteOfDay = 18 * 60),
            evaluator.evaluate(app, 0, DayOfWeek.MONDAY, 8 * 60)
        )
        assertEquals(
            BlockDecision.Blocked(BlockReason.SCHEDULE, unblockMinuteOfDay = 18 * 60),
            evaluator.evaluate(app, 0, DayOfWeek.MONDAY, 17 * 60 + 59)
        )
        assertEquals(BlockDecision.Allowed, evaluator.evaluate(app, 0, DayOfWeek.MONDAY, 18 * 60))
    }

    @Test
    fun `overnight schedule active only on Monday blocks Mon 23h30 and Tue 02h00 and allows Tue 07h00 and Tue 22h30`() {
        val mondayNight = BlockSchedule(
            id = 11,
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
            daysOfWeek = WeekdayMask.of(DayOfWeek.MONDAY),
            isEnabled = true
        )
        val app = managedApp(schedules = listOf(mondayNight))

        assertEquals(
            BlockDecision.Blocked(BlockReason.SCHEDULE, unblockMinuteOfDay = 7 * 60),
            evaluator.evaluate(app, 0, DayOfWeek.MONDAY, 23 * 60 + 30)
        )
        assertEquals(
            BlockDecision.Blocked(BlockReason.SCHEDULE, unblockMinuteOfDay = 7 * 60),
            evaluator.evaluate(app, 0, DayOfWeek.TUESDAY, 2 * 60)
        )
        assertEquals(BlockDecision.Allowed, evaluator.evaluate(app, 0, DayOfWeek.TUESDAY, 7 * 60))
        assertEquals(BlockDecision.Allowed, evaluator.evaluate(app, 0, DayOfWeek.TUESDAY, 22 * 60 + 30))
    }

    @Test
    fun `degenerate schedule with start equal to end is safely ignored`() {
        val degenerate = BlockSchedule(
            id = 12,
            startMinuteOfDay = 600,
            endMinuteOfDay = 600,
            daysOfWeek = WeekdayMask(WeekdayMask.ALL_DAYS),
            isEnabled = true
        )
        val app = managedApp(schedules = listOf(degenerate))
        assertEquals(BlockDecision.Allowed, evaluator.evaluate(app, 0, DayOfWeek.WEDNESDAY, 600))
    }
}
