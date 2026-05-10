package com.example.postin.features.provisioning.ui.wifi

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.postin.R
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.core.ui.util.ObserveAsEvents
import com.example.postin.features.provisioning.ui.components.ProvisioningWifiScanStep
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WifiRoot(
    onProvisioningSuccess: () -> Unit,
    onNavigateBack: () -> Unit,
    onReset: () -> Unit,
    wifiViewModel: WifiViewModel = koinViewModel(),
) {
    val wifiState by wifiViewModel.wifiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    ObserveAsEvents(wifiViewModel.uiEvents) { event ->
        when (event) {
            is WifiScreenEffect.ShowSnackbar -> {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(event.message.asString(context))
                }
            }
            is WifiScreenEffect.ProvisioningSuccess -> {
                onProvisioningSuccess()
            }
        }
    }

    WifiScreen(
        wifiState = wifiState,
        snackbarHostState = snackbarHostState,
        onAction = wifiViewModel::onAction,
        onReset = onReset,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WifiScreen(
    wifiState: WifiState,
    snackbarHostState: SnackbarHostState,
    onAction: (WifiScreenAction) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(text = stringResource(R.string.provisioning_step_wifi_title))
                },
                navigationIcon = {
                    TextButton(onClick = onReset) {
                        Text(text = stringResource(R.string.reset))
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize(),
    ) { contentPadding ->
        ProvisioningWifiScanStep(
            wifiNetworks = wifiState.wifiNetworks,
            isScanning = wifiState.isScanning,
            isProvisioning = wifiState.isProvisioning,
            selectedWifi = wifiState.selectedWifi,
            onNetworkSelected = { network ->
                onAction(WifiScreenAction.SelectWifiNetwork(network))
            },
            onStartScanClicked = {
                onAction(WifiScreenAction.StartWifiScan)
            },
            onSendConfigurationClicked = { ssid, password ->
                onAction(WifiScreenAction.ConfirmProvisioning(ssid, password))
            },
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
        )
    }
}

@Preview
@Composable
private fun WifiScreenPreview() {
    PostInPreview {
        WifiScreen(
            wifiState = WifiState(),
            snackbarHostState = SnackbarHostState(),
            onAction = {},
            onReset = {},
        )
    }
}
