package com.example.postin.features.auth.ui.login

import com.example.postin.core.common.UiText

data class LoginState(
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val isLoggingIn: Boolean = false,
)