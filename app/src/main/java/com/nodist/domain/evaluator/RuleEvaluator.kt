package com.nodist.domain.evaluator

import com.nodist.domain.model.BlockDecision
import com.nodist.domain.model.BlockReason
import com.nodist.domain.model.BlockSchedule
import com.nodist.domain.model.ManagedApp
import com.nodist.domain.model.WeekdayMask
import java.time.DayOfWeek

interface RuleEvaluator {
    fun evaluate(
        dailyLimitMinutes: Int?,
        usedMinutesToday: Int,
        schedules: List<BlockSchedule>,
        currentMinuteOfDay: Int,
        currentDayOfWeek: Int,
        previousDayOfWeek: Int
    ): BlockDecision

    fun evaluate(
        app: ManagedApp,
        usedMinutesToday: Int,
        dayOfWeek: DayOfWeek,
        currentMinuteOfDay: Int
    ): BlockDecision

    fun isScheduleActive(
        schedule: BlockSchedule,
        currentMinuteOfDay: Int,
        currentDayOfWeek: Int,
        previousDayOfWeek: Int
    ): Boolean
}

class DefaultRuleEvaluator : RuleEvaluator {

    override fun evaluate(
        dailyLimitMinutes: Int?,
        usedMinutesToday: Int,
        schedules: List<BlockSchedule>,
        currentMinuteOfDay: Int,
        currentDayOfWeek: Int,
        previousDayOfWeek: Int
    ): BlockDecision {
        // Priority rule: DAILY_LIMIT always takes precedence over SCHEDULE.
        if (dailyLimitMinutes != null && usedMinutesToday >= dailyLimitMinutes) {
            return BlockDecision.Blocked(
                reason = BlockReason.DAILY_LIMIT,
                limitMinutes = dailyLimitMinutes
            )
        }

        val activeSchedules = schedules.filter { schedule ->
            isScheduleActive(
                schedule = schedule,
                currentMinuteOfDay = currentMinuteOfDay,
                currentDayOfWeek = currentDayOfWeek,
                previousDayOfWeek = previousDayOfWeek
            )
        }
        if (activeSchedules.isEmpty()) {
            return BlockDecision.Allowed
        }

        val furthestEndingSchedule = activeSchedules.maxBy { schedule ->
            remainingMinutesUntilEnd(currentMinuteOfDay, schedule.endMinuteOfDay)
        }

        return BlockDecision.Blocked(
            reason = BlockReason.SCHEDULE,
            unblockMinuteOfDay = furthestEndingSchedule.endMinuteOfDay
        )
    }

    override fun evaluate(
        app: ManagedApp,
        usedMinutesToday: Int,
        dayOfWeek: DayOfWeek,
        currentMinuteOfDay: Int
    ): BlockDecision {
        if (!app.isMonitoringEnabled) {
            return BlockDecision.Allowed
        }
        return evaluate(
            dailyLimitMinutes = app.dailyLimitMinutes,
            usedMinutesToday = usedMinutesToday,
            schedules = app.schedules,
            currentMinuteOfDay = currentMinuteOfDay,
            currentDayOfWeek = WeekdayMask.bitFor(dayOfWeek),
            previousDayOfWeek = WeekdayMask.previousDayBit(dayOfWeek)
        )
    }

    override fun isScheduleActive(
        schedule: BlockSchedule,
        currentMinuteOfDay: Int,
        currentDayOfWeek: Int,
        previousDayOfWeek: Int
    ): Boolean {
        if (!schedule.isEnabled || !schedule.daysOfWeek.isValid()) return false
        if (schedule.startMinuteOfDay == schedule.endMinuteOfDay) return false
        if (currentMinuteOfDay !in 0 until MINUTES_PER_DAY) return false

        return if (schedule.startMinuteOfDay < schedule.endMinuteOfDay) {
            // Same-day schedule: [start, end)
            schedule.daysOfWeek.containsBit(currentDayOfWeek) &&
                currentMinuteOfDay in schedule.startMinuteOfDay until schedule.endMinuteOfDay
        } else {
            // Overnight schedule crossing midnight:
            // [start, 24:00) on currentDayOfWeek OR [00:00, end) when previousDayOfWeek is active
            val inEveningPart =
                schedule.daysOfWeek.containsBit(currentDayOfWeek) &&
                    currentMinuteOfDay >= schedule.startMinuteOfDay
            val inMorningPart =
                schedule.daysOfWeek.containsBit(previousDayOfWeek) &&
                    currentMinuteOfDay < schedule.endMinuteOfDay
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

    companion object {
        private const val MINUTES_PER_DAY = 1440
    }
}
