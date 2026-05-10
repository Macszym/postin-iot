package com.example.postin.features.auth.ui.login.mapper

import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.core.model.auth.LoginError
import com.example.postin.core.ui.mapper.asUiText

fun LoginError.asUiText(): UiText {
    return when (this) {
        is LoginError.Common -> this.error.asUiText()
        LoginError.InvalidCredentials -> UiText.StringResource(R.string.login_error_invalid_credentials)
    }
}