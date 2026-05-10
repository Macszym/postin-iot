package com.example.postin.features.auth.domain.usecase

import com.example.postin.core.common.Error
import com.example.postin.core.common.Result

class ValidateEmailUseCase {

    operator fun invoke(email: String): Result<Unit, EmailValidationError> {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) {
            return Result.Error(EmailValidationError.EMAIL_BLANK)
        }
        if (normalized.length < MIN_LENGTH) {
            return Result.Error(EmailValidationError.TOO_SHORT)
        }
        if (normalized.length > MAX_LENGTH) {
            return Result.Error(EmailValidationError.TOO_LONG)
        }
        if (!normalized.matches(EMAIL_REGEX)) {
            return Result.Error(EmailValidationError.INVALID_EMAIL)
        }
        return Result.Success(Unit)
    }

    enum class EmailValidationError : Error {
        EMAIL_BLANK,
        TOO_SHORT,
        TOO_LONG,
        INVALID_EMAIL
    }

    companion object {
        private const val MIN_LENGTH = 2
        private const val MAX_LENGTH = 100
        private val EMAIL_REGEX = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")
    }
}