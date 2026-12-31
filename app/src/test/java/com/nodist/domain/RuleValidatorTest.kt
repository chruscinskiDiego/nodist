package com.nodist.domain

import com.nodist.domain.evaluator.RuleValidator
import com.nodist.domain.evaluator.ValidationResult
import com.nodist.domain.model.WeekdayMask
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class RuleValidatorTest {

    @Test
    fun `daily limit accepts null and 1 to 1440`() {
        assertTrue(RuleValidator.validateDailyLimit(null) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateDailyLimit(1) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateDailyLimit(30) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateDailyLimit(1440) is ValidationResult.Valid)
    }

    @Test
    fun `daily limit rejects zero, negative, and above 1440`() {
        assertTrue(RuleValidator.validateDailyLimit(0) is ValidationResult.Invalid)
        assertTrue(RuleValidator.validateDailyLimit(-5) is ValidationResult.Invalid)
        assertTrue(RuleValidator.validateDailyLimit(1441) is ValidationResult.Invalid)
    }

    @Test
    fun `schedule accepts valid daytime and overnight ranges`() {
        val mask = WeekdayMask.of(DayOfWeek.MONDAY)
        assertTrue(RuleValidator.validateSchedule(480, 1080, mask) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateSchedule(1320, 420, mask) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateSchedule(0, 1439, mask) is ValidationResult.Valid)
    }

    @Test
    fun `schedule rejects equal times, out of bounds, and empty weekday mask`() {
        val mask = WeekdayMask.of(DayOfWeek.MONDAY)
        assertTrue(RuleValidator.validateSchedule(600, 600, mask) is ValidationResult.Invalid)
        assertTrue(RuleValidator.validateSchedule(-1, 600, mask) is ValidationResult.Invalid)
        assertTrue(RuleValidator.validateSchedule(600, 1440, mask) is ValidationResult.Invalid)
        assertTrue(RuleValidator.validateSchedule(480, 1080, WeekdayMask(0)) is ValidationResult.Invalid)
        assertTrue(RuleValidator.validateSchedule(480, 1080, WeekdayMask(128)) is ValidationResult.Invalid)
    }
}
