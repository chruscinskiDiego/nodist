package com.example.nodist.domain

import com.example.nodist.domain.model.WeekdayMask

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val message: String) : ValidationResult
}

object RuleValidator {
    const val MIN_DAILY_LIMIT_MINUTES = 1
    const val MAX_DAILY_LIMIT_MINUTES = 1440
    const val MIN_MINUTE_OF_DAY = 0
    const val MAX_MINUTE_OF_DAY = 1439

    fun validateDailyLimit(minutes: Int?): ValidationResult {
        if (minutes == null) return ValidationResult.Valid
        return if (minutes in MIN_DAILY_LIMIT_MINUTES..MAX_DAILY_LIMIT_MINUTES) {
            ValidationResult.Valid
        } else {
            ValidationResult.Invalid(
                "O limite diário deve estar entre $MIN_DAILY_LIMIT_MINUTES e $MAX_DAILY_LIMIT_MINUTES minutos."
            )
        }
    }

    fun validateSchedule(
        startMinuteOfDay: Int,
        endMinuteOfDay: Int,
        daysOfWeek: WeekdayMask
    ): ValidationResult {
        if (startMinuteOfDay !in MIN_MINUTE_OF_DAY..MAX_MINUTE_OF_DAY ||
            endMinuteOfDay !in MIN_MINUTE_OF_DAY..MAX_MINUTE_OF_DAY
        ) {
            return ValidationResult.Invalid("Horário inválido: deve estar entre 00:00 e 23:59.")
        }
        if (startMinuteOfDay == endMinuteOfDay) {
            return ValidationResult.Invalid("A hora de início e a hora de término não podem ser iguais.")
        }
        if (!daysOfWeek.isValid()) {
            return ValidationResult.Invalid("Selecione pelo menos um dia da semana.")
        }
        return ValidationResult.Valid
    }
}
