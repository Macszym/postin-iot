package com.example.postin.features.auth.ui.register

import com.example.postin.core.common.UiText

sealed interface RegisterScreenEffect {

    data class ShowSnackbar(val message: UiText) : RegisterScreenEffect

    data object RegisterSuccess : RegisterScreenEffect

}