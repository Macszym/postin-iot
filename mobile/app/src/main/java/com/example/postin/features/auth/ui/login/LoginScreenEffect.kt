package com.example.postin.features.auth.ui.login

import com.example.postin.core.common.UiText

sealed interface LoginScreenEffect {

    data class ShowSnackbar(val message: UiText) : LoginScreenEffect

    data object LoginSuccess : LoginScreenEffect

}