package com.example.nodist.domain

import com.example.nodist.domain.model.BlockReason
import com.example.nodist.domain.model.EvaluationResult
import com.example.nodist.domain.model.MonitoredAppRules
import com.example.nodist.domain.model.ScheduleRule
import java.time.DayOfWeek

interface RuleEvaluator {
    fun evaluate(
        rules: MonitoredAppRules,
        usageMinutesToday: Int,
        dayOfWeek: DayOfWeek,
        currentMinuteOfDay: Int
    ): EvaluationResult

    fun isScheduleActive(
        rule: ScheduleRule,
        dayOfWeek: DayOfWeek,
        currentMinuteOfDay: Int
    ): Boolean
}

class DefaultRuleEvaluator : RuleEvaluator {

    override fun evaluate(
        rules: MonitoredAppRules,
        usageMinutesToday: Int,
        dayOfWeek: DayOfWeek,
        currentMinuteOfDay: Int
    ): EvaluationResult {
        if (!rules.isMonitoringEnabled) {
            return EvaluationResult.Allowed
        }

        // Priority rule (FR-010): DAILY_LIMIT always takes precedence over SCHEDULE.
        val dailyLimit = rules.dailyLimitMinutes
        if (dailyLimit != null && usageMinutesToday >= dailyLimit) {
            return EvaluationResult.Blocked(
                reason = BlockReason.DAILY_LIMIT,
                dailyLimitMinutes = dailyLimit
            )
        }

        val activeSchedules = rules.schedules.filter { schedule ->
            isScheduleActive(schedule, dayOfWeek, currentMinuteOfDay)
        }
        if (activeSchedules.isEmpty()) {
            return EvaluationResult.Allowed
        }

        val furthestEndingSchedule = activeSchedules.maxBy { schedule ->
            remainingMinutesUntilEnd(currentMinuteOfDay, schedule.endMinuteOfDay)
        }

        return EvaluationResult.Blocked(
            reason = BlockReason.SCHEDULE,
            blockedUntilMinuteOfDay = furthestEndingSchedule.endMinuteOfDay
        )
    }

    override fun isScheduleActive(
        rule: ScheduleRule,
        dayOfWeek: DayOfWeek,
        currentMinuteOfDay: Int
    ): Boolean {
        if (!rule.isEnabled || !rule.daysOfWeek.isValid()) return false
        if (rule.startMinuteOfDay == rule.endMinuteOfDay) return false
        if (currentMinuteOfDay !in 0 until MINUTES_PER_DAY) return false

        return if (rule.startMinuteOfDay < rule.endMinuteOfDay) {
            // Same-day schedule: [start, end)
            rule.daysOfWeek.contains(dayOfWeek) &&
                currentMinuteOfDay in rule.startMinuteOfDay until rule.endMinuteOfDay
        } else {
            // Overnight schedule crossing midnight: [start, 24:00) on selected day OR [00:00, end) on following day
            val inEveningPart =
                currentMinuteOfDay >= rule.startMinuteOfDay && rule.daysOfWeek.contains(dayOfWeek)
            val inMorningPart =
                currentMinuteOfDay < rule.endMinuteOfDay && rule.daysOfWeek.contains(dayOfWeek.previousDay())
            inEveningPart || inMorningPart
        }
    }

    private fun remainingMinutesUntilEnd(currentMinuteOfDay: Int, endMinuteOfDay: Int): Int {
        return if (currentMinuteOfDay < endMinuteOfDay) {
            endMinuteOfDay - currentMinuteOfDay
        } else {
            (MINUTES_PER_DAY - currentMinuteOfDay) + endMinuteOfDay
        }
    }

    private fun DayOfWeek.previousDay(): DayOfWeek = this.minus(1)

    companion object {
        private const val MINUTES_PER_DAY = 1440
    }
}
