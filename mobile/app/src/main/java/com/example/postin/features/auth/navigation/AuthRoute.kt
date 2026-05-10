package com.example.postin.features.auth.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface AuthRoute {

    @Serializable
    data object Root : AuthRoute, NavKey

    @Serializable
    data object Login : AuthRoute, NavKey

    @Serializable
    data object Register : AuthRoute, NavKey

    @Serializable
    data object ResetPassword: AuthRoute, NavKey

}