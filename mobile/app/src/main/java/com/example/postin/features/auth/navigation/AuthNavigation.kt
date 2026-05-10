package com.example.postin.features.auth.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.postin.features.auth.ui.login.LoginRoot
import com.example.postin.features.auth.ui.register.RegisterRoot

@Composable
fun AuthNavigation(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val authBackStack = rememberNavBackStack(AuthRoute.Login)
    NavDisplay(
        backStack = authBackStack,
        entryProvider = entryProvider {
            entry<AuthRoute.Login> {
                LoginRoot(
                    navigateToRegisterScreen = { authBackStack.add(AuthRoute.Register) },
                    onLoginSuccess = onAuthSuccess,
                )
            }
            entry<AuthRoute.Register> {
                RegisterRoot(
                    navigateToLoginScreen = { authBackStack.removeLastOrNull() },
                    onRegisterSuccess = onAuthSuccess,
                )
            }
            entry<AuthRoute.ResetPassword> {

            }
        },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        modifier = modifier,
    )
}