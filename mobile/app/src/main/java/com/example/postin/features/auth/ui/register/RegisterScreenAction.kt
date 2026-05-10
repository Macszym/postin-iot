package com.example.postin.features.auth.ui.register

sealed interface RegisterScreenAction {

    data object NavigateToLogin: RegisterScreenAction

    data object ValidateEmail: RegisterScreenAction

    data object ValidatePassword: RegisterScreenAction

    data object ValidateEmailOnBlur: RegisterScreenAction

    data object ValidatePasswordOnBlur: RegisterScreenAction

    data object SignUpClicked: RegisterScreenAction

}