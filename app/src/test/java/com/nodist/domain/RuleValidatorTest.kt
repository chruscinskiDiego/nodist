package com.nodist.domain

import com.nodist.domain.evaluator.RuleValidator
import com.nodist.domain.evaluator.ValidationError
import com.nodist.domain.evaluator.ValidationResult
import com.nodist.domain.model.WeekdayMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class RuleValidatorTest {

    @Test
    fun `package name rejects blank and self-blocking with typed error codes`() {
        val empty = RuleValidator.validatePackageName("   ", "com.nodist") as ValidationResult.Invalid
        assertEquals(ValidationError.EMPTY_PACKAGE_NAME, empty.errorCode)

        val self = RuleValidator.validatePackageName("com.nodist", "com.nodist") as ValidationResult.Invalid
        assertEquals(ValidationError.SELF_BLOCK_NOT_ALLOWED, self.errorCode)

        assertTrue(RuleValidator.validatePackageName("com.instagram.android", "com.nodist") is ValidationResult.Valid)
    }

    @Test
    fun `daily limit accepts null and 1 to 1440`() {
        assertTrue(RuleValidator.validateDailyLimit(null) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateDailyLimit(1) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateDailyLimit(30) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateDailyLimit(1440) is ValidationResult.Valid)
    }

    @Test
    fun `daily limit rejects zero, negative, and above 1440 with INVALID_DAILY_LIMIT`() {
        listOf(0, -5, 1441).forEach { invalid ->
            val result = RuleValidator.validateDailyLimit(invalid) as ValidationResult.Invalid
            assertEquals(ValidationError.INVALID_DAILY_LIMIT, result.errorCode)
        }
    }

    @Test
    fun `schedule accepts valid daytime and overnight ranges`() {
        val mask = WeekdayMask.of(DayOfWeek.MONDAY)
        assertTrue(RuleValidator.validateSchedule(480, 1080, mask) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateSchedule(1320, 420, mask) is ValidationResult.Valid)
        assertTrue(RuleValidator.validateSchedule(0, 1439, mask) is ValidationResult.Valid)
    }

    @Test
    fun `schedule rejects equal times, out of bounds, and empty weekday mask with typed error codes`() {
        val mask = WeekdayMask.of(DayOfWeek.MONDAY)

        val same = RuleValidator.validateSchedule(600, 600, mask) as ValidationResult.Invalid
        assertEquals(ValidationError.SAME_START_AND_END_TIME, same.errorCode)

        val negativeStart = RuleValidator.validateSchedule(-1, 600, mask) as ValidationResult.Invalid
        assertEquals(ValidationError.INVALID_MINUTE_OF_DAY, negativeStart.errorCode)

        val overflowEnd = RuleValidator.validateSchedule(600, 1440, mask) as ValidationResult.Invalid
        assertEquals(ValidationError.INVALID_MINUTE_OF_DAY, overflowEnd.errorCode)

        val emptyMask = RuleValidator.validateSchedule(480, 1080, WeekdayMask(0)) as ValidationResult.Invalid
        assertEquals(ValidationError.EMPTY_DAYS_MASK, emptyMask.errorCode)

        val overflowMask = RuleValidator.validateSchedule(480, 1080, WeekdayMask(128)) as ValidationResult.Invalid
        assertEquals(ValidationError.EMPTY_DAYS_MASK, overflowMask.errorCode)
    }
}
