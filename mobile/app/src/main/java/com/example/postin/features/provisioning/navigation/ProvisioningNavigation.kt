package com.example.postin.features.provisioning.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.postin.features.provisioning.ui.proof.ProofRoot
import com.example.postin.features.provisioning.ui.scan.ScanRoot
import com.example.postin.features.provisioning.ui.shared.ProvisioningFlowViewModel
import com.example.postin.features.provisioning.ui.success.SuccessRoot
import com.example.postin.features.provisioning.ui.wifi.WifiRoot
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProvisioningNavigation(
    onProvisioningComplete: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val flowViewModel: ProvisioningFlowViewModel = koinViewModel()
    val provisioningBackStack = rememberNavBackStack(ProvisioningRoute.Scan)

    DisposableEffect(Unit) {
        onDispose {
            flowViewModel.cancelAndCleanup()
        }
    }

    NavDisplay(
        backStack = provisioningBackStack,
        onBack = {
            if (provisioningBackStack.size > 1) {
                provisioningBackStack.removeLastOrNull()
            } else {
                flowViewModel.cancelAndCleanup()
                onNavigateBack()
            }
        },
        entryProvider = entryProvider {
            entry<ProvisioningRoute.Scan> {
                ScanRoot(
                    onDeviceConnected = {
                        provisioningBackStack.add(ProvisioningRoute.Proof)
                    },
                    onNavigateBack = {
                        flowViewModel.cancelAndCleanup()
                        onNavigateBack()
                    },
                )
            }
            entry<ProvisioningRoute.Proof> {
                ProofRoot(
                    onSessionEstablished = {
                        provisioningBackStack.add(ProvisioningRoute.Wifi)
                    },
                    onNavigateBack = {
                        provisioningBackStack.removeLastOrNull()
                    },
                    onReset = {
                        flowViewModel.cancelAndCleanup()
                        provisioningBackStack.clear()
                        provisioningBackStack.add(ProvisioningRoute.Scan)
                    },
                )
            }
            entry<ProvisioningRoute.Wifi> {
                WifiRoot(
                    onProvisioningSuccess = {
                        provisioningBackStack.add(ProvisioningRoute.Success)
                    },
                    onNavigateBack = {
                        provisioningBackStack.removeLastOrNull()
                    },
                    onReset = {
                        flowViewModel.cancelAndCleanup()
                        provisioningBackStack.clear()
                        provisioningBackStack.add(ProvisioningRoute.Scan)
                    },
                )
            }
            entry<ProvisioningRoute.Success> {
                SuccessRoot(
                    onFinish = onProvisioningComplete,
                    onPairAnother = {
                        flowViewModel.cancelAndCleanup()
                        provisioningBackStack.clear()
                        provisioningBackStack.add(ProvisioningRoute.Scan)
                    },
                )
            }
        },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        transitionSpec = {
            slideInHorizontally { it } + fadeIn() togetherWith
                    slideOutHorizontally { -it } + fadeOut()
        },
        popTransitionSpec = {
            slideInHorizontally { -it } + fadeIn() togetherWith
                    slideOutHorizontally { it } + fadeOut()
        },
        predictivePopTransitionSpec = {
            slideInHorizontally { -it } + fadeIn() togetherWith
                    slideOutHorizontally { it } + fadeOut()
        },
        modifier = modifier,
    )
}
