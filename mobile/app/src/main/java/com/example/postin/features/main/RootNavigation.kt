package com.example.postin.features.main

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.example.postin.features.auth.navigation.AuthRoute
import com.example.postin.features.auth.navigation.authGraph
import com.example.postin.features.dashboard.navigation.DashboardRoute
import com.example.postin.features.dashboard.navigation.dashboardGraph
import com.example.postin.features.mailbox.navigation.MailboxRoute
import com.example.postin.features.mailbox.navigation.mailboxGraph
import com.example.postin.features.provisioning.navigation.ProvisioningRoute
import com.example.postin.features.provisioning.navigation.provisioningGraph
import com.example.postin.features.settings.navigation.SettingsRoute
import com.example.postin.features.settings.navigation.settingsGraph

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RootNavigation(
    startDestination: NavKey,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(startDestination)
    val dialogStrategy = remember { DialogSceneStrategy<NavKey>() }

    NavDisplay(
        backStack = backStack,
        sceneStrategy = dialogStrategy,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            authGraph(
                onAuthSuccess = {
                    backStack.clear()
                    backStack.add(DashboardRoute)
                }
            )
            dashboardGraph(
                navigateToMailbox = { mailbox ->
                    backStack.add(MailboxRoute(mailbox.id, mailbox))
                },
                navigateToPairing = {
                    backStack.add(ProvisioningRoute.Root)
                },
                openSettings = {
                    backStack.add(SettingsRoute)
                },
            )
            mailboxGraph(
                navigateBack = {
                    backStack.removeLastOrNull()
                },
                openSettings = {
                    backStack.add(SettingsRoute)
                },
            )
            provisioningGraph(
                onProvisioningComplete = {
                    backStack.removeLastOrNull()
                },
                onNavigateBack = {
                    backStack.removeLastOrNull()
                },
            )
            settingsGraph(
                navigateBack = {
                    backStack.removeLastOrNull()
                },
                onLogout = {
                    backStack.clear()
                    backStack.add(AuthRoute.Root)
                },
            )
        },
        transitionSpec = {
            fadeIn() togetherWith fadeOut()
        },
        popTransitionSpec = {
            fadeIn() togetherWith fadeOut()
        },
        predictivePopTransitionSpec = {
            fadeIn() togetherWith fadeOut()
        },
        modifier = modifier,
    )
}