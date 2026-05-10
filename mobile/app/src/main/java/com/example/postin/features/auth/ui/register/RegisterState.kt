package com.example.postin.features.auth.ui.register

import com.example.postin.core.common.UiText

data class RegisterState(
    val emailError: UiText? = null,
    val emailIsDirty: Boolean = false,
    val passwordError: UiText? = null,
    val passwordIsDirty: Boolean = false,
    val confirmPasswordError: UiText? = null,
    val isRegistering: Boolean = false,
) {
    val hasAnyErrors: Boolean
        get() = emailError != null || passwordError != null
}