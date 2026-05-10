package com.example.postin.features.auth.domain.usecase

import com.example.postin.core.common.Error
import com.example.postin.core.common.Result

class ValidatePasswordUseCase {

    operator fun invoke(password: String): Result<Unit, PasswordValidationError> {
        if (password.isBlank()) {
            return Result.Error(PasswordValidationError.PASSWORD_BLANK)
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return Result.Error(PasswordValidationError.PASSWORD_TOO_SHORT)
        }
        if (password.length > MAX_PASSWORD_LENGTH) {
            return Result.Error(PasswordValidationError.PASSWORD_TOO_LONG)
        }
        val containsDigits = password.any { it.isDigit() }
        if (!containsDigits) {
            return Result.Error(PasswordValidationError.PASSWORD_NO_DIGIT)
        }
        val containsLetters = password.any { it.isLetter() }
        if (!containsLetters) {
            return Result.Error(PasswordValidationError.PASSWORD_NO_LETTER)
        }
        return Result.Success(Unit)
    }

    enum class PasswordValidationError: Error {
        PASSWORD_BLANK,
        PASSWORD_TOO_SHORT,
        PASSWORD_TOO_LONG,
        PASSWORD_NO_LETTER,
        PASSWORD_NO_DIGIT,
    }

    companion object {
        private const val MIN_PASSWORD_LENGTH = 8
        private const val MAX_PASSWORD_LENGTH = 128
    }
}