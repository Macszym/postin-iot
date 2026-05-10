package com.example.postin.features.auth.ui.register.mapper

import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.features.auth.domain.usecase.ValidateEmailUseCase

fun ValidateEmailUseCase.EmailValidationError.asUiText(): UiText {
    return when (this) {
        ValidateEmailUseCase.EmailValidationError.EMAIL_BLANK -> UiText.StringResource(R.string.email_blank)
        ValidateEmailUseCase.EmailValidationError.INVALID_EMAIL -> UiText.StringResource(R.string.invalid_email)
        ValidateEmailUseCase.EmailValidationError.TOO_LONG -> UiText.StringResource(R.string.email_too_long)
        ValidateEmailUseCase.EmailValidationError.TOO_SHORT -> UiText.StringResource(R.string.email_too_short)
    }
}