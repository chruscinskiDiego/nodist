package com.nodist.domain.evaluator

import com.nodist.domain.model.WeekdayMask

enum class ValidationError {
    EMPTY_PACKAGE_NAME,
    SELF_BLOCK_NOT_ALLOWED,
    INVALID_DAILY_LIMIT,
    INVALID_MINUTE_OF_DAY,
    SAME_START_AND_END_TIME,
    EMPTY_DAYS_MASK
}

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(
        val errorCode: ValidationError,
        val message: String
    ) : ValidationResult
}

object RuleValidator {
    const val MIN_DAILY_LIMIT_MINUTES = 1
    const val MAX_DAILY_LIMIT_MINUTES = 1440
    const val MIN_MINUTE_OF_DAY = 0
    const val MAX_MINUTE_OF_DAY = 1439

    fun validatePackageName(
        packageName: String,
        ownPackageName: String
    ): ValidationResult {
        if (packageName.isBlank()) {
            return ValidationResult.Invalid(
                errorCode = ValidationError.EMPTY_PACKAGE_NAME,
                message = "O identificador do aplicativo não pode ser vazio."
            )
        }
        if (packageName == ownPackageName) {
            return ValidationResult.Invalid(
                errorCode = ValidationError.SELF_BLOCK_NOT_ALLOWED,
                message = "O próprio Nodist não pode ser bloqueado."
            )
        }
        return ValidationResult.Valid
    }

    fun validateDailyLimit(minutes: Int?): ValidationResult {
        if (minutes == null) return ValidationResult.Valid
        return if (minutes in MIN_DAILY_LIMIT_MINUTES..MAX_DAILY_LIMIT_MINUTES) {
            ValidationResult.Valid
        } else {
            ValidationResult.Invalid(
                errorCode = ValidationError.INVALID_DAILY_LIMIT,
                message = "O limite diário deve estar entre $MIN_DAILY_LIMIT_MINUTES e $MAX_DAILY_LIMIT_MINUTES minutos."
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
            return ValidationResult.Invalid(
                errorCode = ValidationError.INVALID_MINUTE_OF_DAY,
                message = "Horário inválido: deve estar entre 00:00 e 23:59."
            )
        }
        if (startMinuteOfDay == endMinuteOfDay) {
            return ValidationResult.Invalid(
                errorCode = ValidationError.SAME_START_AND_END_TIME,
                message = "O horário de término deve ser diferente do início."
            )
        }
        if (!daysOfWeek.isValid()) {
            return ValidationResult.Invalid(
                errorCode = ValidationError.EMPTY_DAYS_MASK,
                message = "Selecione pelo menos um dia da semana."
            )
        }
        return ValidationResult.Valid
    }
}
