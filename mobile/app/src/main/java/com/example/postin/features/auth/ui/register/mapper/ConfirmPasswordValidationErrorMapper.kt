package com.example.postin.features.auth.ui.register.mapper

import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.features.auth.domain.usecase.ValidateConfirmPasswordUseCase

fun ValidateConfirmPasswordUseCase.ConfirmPasswordValidationError.asUiText(): UiText {
    return when (this) {
        ValidateConfirmPasswordUseCase.ConfirmPasswordValidationError.PASSWORDS_DO_NOT_MATCH -> {
            UiText.StringResource(R.string.passwords_do_not_match)
        }
    }
}