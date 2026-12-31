package com.example.nodist.domain

import com.example.nodist.domain.model.BlockReason
import com.example.nodist.domain.model.EvaluationResult
import com.example.nodist.domain.model.MonitoredAppRules
import com.example.nodist.domain.model.ScheduleRule
import com.example.nodist.domain.model.WeekdayMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class RuleEvaluatorTest {

    private val evaluator: RuleEvaluator = DefaultRuleEvaluator()

    private fun appRules(
        enabled: Boolean = true,
        dailyLimit: Int? = null,
        schedules: List<ScheduleRule> = emptyList()
    ) = MonitoredAppRules(
        packageName = "com.instagram.android",
        appName = "Instagram",
        isMonitoringEnabled = enabled,
        dailyLimitMinutes = dailyLimit,
        schedules = schedules
    )

    @Test
    fun `disabled monitoring always allows access`() {
        val rules = appRules(
            enabled = false,
            dailyLimit = 10,
            schedules = listOf(
                ScheduleRule(1, 0, 1439, WeekdayMask(WeekdayMask.ALL_DAYS), isEnabled = true)
            )
        )
        val result = evaluator.evaluate(rules, usageMinutesToday = 999, DayOfWeek.MONDAY, 600)
        assertEquals(EvaluationResult.Allowed, result)
    }

    @Test
    fun `daily limit allows below limit and blocks at or above limit`() {
        val rules = appRules(dailyLimit = 30)

        assertEquals(
            EvaluationResult.Allowed,
            evaluator.evaluate(rules, usageMinutesToday = 29, DayOfWeek.TUESDAY, 600)
        )
        assertEquals(
            EvaluationResult.Blocked(reason = BlockReason.DAILY_LIMIT, dailyLimitMinutes = 30),
            evaluator.evaluate(rules, usageMinutesToday = 30, DayOfWeek.TUESDAY, 600)
        )
        assertEquals(
            EvaluationResult.Blocked(reason = BlockReason.DAILY_LIMIT, dailyLimitMinutes = 30),
            evaluator.evaluate(rules, usageMinutesToday = 45, DayOfWeek.TUESDAY, 600)
        )
    }

    @Test
    fun `same-day schedule blocks inside interval on selected weekdays only`() {
        val workHours = ScheduleRule(
            id = 1,
            startMinuteOfDay = 8 * 60,
            endMinuteOfDay = 18 * 60,
            daysOfWeek = WeekdayMask(WeekdayMask.WEEKDAYS),
            isEnabled = true
        )
        val rules = appRules(schedules = listOf(workHours))

        // Wednesday 10:30 -> blocked until 18:00
        assertEquals(
            EvaluationResult.Blocked(reason = BlockReason.SCHEDULE, blockedUntilMinuteOfDay = 18 * 60),
            evaluator.evaluate(rules, usageMinutesToday = 0, DayOfWeek.WEDNESDAY, 10 * 60 + 30)
        )
        // Exact start 08:00 -> blocked
        assertTrue(evaluator.isScheduleActive(workHours, DayOfWeek.MONDAY, 8 * 60))
        // Exact end 18:00 -> allowed
        assertFalse(evaluator.isScheduleActive(workHours, DayOfWeek.MONDAY, 18 * 60))
        // Saturday 10:30 -> allowed
        assertEquals(
            EvaluationResult.Allowed,
            evaluator.evaluate(rules, usageMinutesToday = 0, DayOfWeek.SATURDAY, 10 * 60 + 30)
        )
    }

    @Test
    fun `overnight schedule crossing midnight blocks evening and next morning`() {
        val fridayNight = ScheduleRule(
            id = 2,
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
            daysOfWeek = WeekdayMask.of(DayOfWeek.FRIDAY),
            isEnabled = true
        )
        val rules = appRules(schedules = listOf(fridayNight))

        // Friday 23:15 -> blocked until 07:00
        assertEquals(
            EvaluationResult.Blocked(reason = BlockReason.SCHEDULE, blockedUntilMinuteOfDay = 7 * 60),
            evaluator.evaluate(rules, usageMinutesToday = 0, DayOfWeek.FRIDAY, 23 * 60 + 15)
        )
        // Saturday 06:30 -> blocked until 07:00 (continuation from Friday)
        assertEquals(
            EvaluationResult.Blocked(reason = BlockReason.SCHEDULE, blockedUntilMinuteOfDay = 7 * 60),
            evaluator.evaluate(rules, usageMinutesToday = 0, DayOfWeek.SATURDAY, 6 * 60 + 30)
        )
        // Saturday 07:00 -> allowed
        assertEquals(
            EvaluationResult.Allowed,
            evaluator.evaluate(rules, usageMinutesToday = 0, DayOfWeek.SATURDAY, 7 * 60)
        )
        // Friday 06:30 -> allowed (Thursday was not selected)
        assertEquals(
            EvaluationResult.Allowed,
            evaluator.evaluate(rules, usageMinutesToday = 0, DayOfWeek.FRIDAY, 6 * 60 + 30)
        )
    }

    @Test
    fun `overnight schedule crossing weekend boundary Saturday to Sunday works`() {
        val saturdayNight = ScheduleRule(
            id = 3,
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
            daysOfWeek = WeekdayMask.of(DayOfWeek.SATURDAY),
            isEnabled = true
        )
        assertTrue(evaluator.isScheduleActive(saturdayNight, DayOfWeek.SUNDAY, 2 * 60))
        assertFalse(evaluator.isScheduleActive(saturdayNight, DayOfWeek.SUNDAY, 7 * 60))
        assertFalse(evaluator.isScheduleActive(saturdayNight, DayOfWeek.MONDAY, 2 * 60))
    }

    @Test
    fun `disabled schedule does not block`() {
        val disabled = ScheduleRule(
            id = 4,
            startMinuteOfDay = 8 * 60,
            endMinuteOfDay = 18 * 60,
            daysOfWeek = WeekdayMask(WeekdayMask.ALL_DAYS),
            isEnabled = false
        )
        val rules = appRules(schedules = listOf(disabled))
        assertEquals(
            EvaluationResult.Allowed,
            evaluator.evaluate(rules, usageMinutesToday = 0, DayOfWeek.WEDNESDAY, 10 * 60)
        )
    }

    @Test
    fun `overlapping active schedules return furthest end time`() {
        val shortRule = ScheduleRule(1, 8 * 60, 12 * 60, WeekdayMask(WeekdayMask.ALL_DAYS), true)
        val longRule = ScheduleRule(2, 10 * 60, 18 * 60, WeekdayMask(WeekdayMask.ALL_DAYS), true)
        val rules = appRules(schedules = listOf(shortRule, longRule))

        val result = evaluator.evaluate(rules, usageMinutesToday = 0, DayOfWeek.MONDAY, 11 * 60)
        assertEquals(
            EvaluationResult.Blocked(reason = BlockReason.SCHEDULE, blockedUntilMinuteOfDay = 18 * 60),
            result
        )
    }

    @Test
    fun `simultaneous daily limit and schedule violation prioritizes DAILY_LIMIT`() {
        val activeSchedule = ScheduleRule(
            id = 1,
            startMinuteOfDay = 8 * 60,
            endMinuteOfDay = 18 * 60,
            daysOfWeek = WeekdayMask(WeekdayMask.ALL_DAYS),
            isEnabled = true
        )
        val rules = appRules(dailyLimit = 30, schedules = listOf(activeSchedule))

        val result = evaluator.evaluate(rules, usageMinutesToday = 35, DayOfWeek.MONDAY, 10 * 60)
        assertEquals(
            EvaluationResult.Blocked(reason = BlockReason.DAILY_LIMIT, dailyLimitMinutes = 30),
            result
        )
    }
}
