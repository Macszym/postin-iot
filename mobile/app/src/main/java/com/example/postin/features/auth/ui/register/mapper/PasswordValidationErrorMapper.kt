package com.example.postin.features.auth.ui.register.mapper

import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.features.auth.domain.usecase.ValidatePasswordUseCase

fun ValidatePasswordUseCase.PasswordValidationError.asUiText(): UiText {
    return when (this) {
        ValidatePasswordUseCase.PasswordValidationError.PASSWORD_BLANK -> {
            UiText.StringResource(R.string.password_blank)
        }
        ValidatePasswordUseCase.PasswordValidationError.PASSWORD_TOO_SHORT -> {
            UiText.StringResource(R.string.password_too_short)
        }
        ValidatePasswordUseCase.PasswordValidationError.PASSWORD_TOO_LONG -> {
            UiText.StringResource(R.string.password_too_long)
        }
        ValidatePasswordUseCase.PasswordValidationError.PASSWORD_NO_DIGIT -> {
            UiText.StringResource(R.string.password_no_digit)
        }
        ValidatePasswordUseCase.PasswordValidationError.PASSWORD_NO_LETTER -> {
            UiText.StringResource(R.string.password_no_letter)
        }
    }
}