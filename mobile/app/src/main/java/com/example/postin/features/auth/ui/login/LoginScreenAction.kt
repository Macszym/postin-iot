package com.example.postin.features.auth.ui.login

sealed interface LoginScreenAction {

    data object SignInClicked: LoginScreenAction

    data object NavigateToRegister: LoginScreenAction

}