package com.example.postin.features.auth.ui.register.mapper

import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.core.model.auth.RegisterError
import com.example.postin.core.ui.mapper.asUiText

fun RegisterError.asUiText(): UiText {
    return when (this) {
        is RegisterError.Common -> this.error.asUiText()
        RegisterError.EmailAlreadyUsed -> UiText.StringResource(R.string.register_error_email_already_used)
    }
}
