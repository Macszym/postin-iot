package com.example.postin.features.auth.domain.usecase

import com.example.postin.core.common.Error
import com.example.postin.core.common.Result

class ValidateConfirmPasswordUseCase {

    operator fun invoke(password: String, confirmPassword: String): Result<Unit, ConfirmPasswordValidationError> {
        if (password != confirmPassword) {
            return Result.Error(ConfirmPasswordValidationError.PASSWORDS_DO_NOT_MATCH)
        }
        return Result.Success(Unit)
    }

    enum class ConfirmPasswordValidationError: Error {
        PASSWORDS_DO_NOT_MATCH
    }

}