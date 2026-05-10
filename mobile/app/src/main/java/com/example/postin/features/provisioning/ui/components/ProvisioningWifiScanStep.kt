package com.example.postin.features.provisioning.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.postin.core.designsystem.components.buttons.PostInButton
import com.example.postin.core.designsystem.theme.ImageSize
import com.example.postin.features.provisioning.domain.model.WifiNetwork
import com.example.postin.features.provisioning.mocks.mockWifiNetworks

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProvisioningWifiScanStep(
    wifiNetworks: List<WifiNetwork>,
    isScanning: Boolean,
    isProvisioning: Boolean,
    selectedWifi: WifiNetwork?,
    onNetworkSelected: (WifiNetwork) -> Unit,
    onStartScanClicked: () -> Unit,
    onSendConfigurationClicked: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    var isSheetOpen by rememberSaveable { mutableStateOf(false) }
    Crossfade(
        targetState = wifiNetworks.isNotEmpty() && !isScanning,
        modifier = modifier.fillMaxSize(),
        label = "wifi_scan_crossfade"
    ) { listVisible ->
        if (!listVisible) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedWifiIcon(
                        isScanning = isScanning,
                        modifier = Modifier.size(ImageSize.large)
                    )

                    Spacer(Modifier.height(24.dp))

                    PostInButton(
                        text = "Scan WiFi Networks",
                        enabled = !isScanning,
                        onClick = onStartScanClicked,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                WifiNetworksList(
                    networks = wifiNetworks,
                    onNetworkSelected = { network ->
                        onNetworkSelected(network)
                        isSheetOpen = true
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (isProvisioning) {
                    ProvisioningDialog()
                }
            }
        }
    }

    if (isSheetOpen && selectedWifi != null && !isProvisioning) {
        WifiConfigBottomSheet(
            wifiNetwork = selectedWifi,
            onDismiss = { isSheetOpen = false },
            onSendConfiguration = onSendConfigurationClicked,
        )
    }
}


@Preview
@Composable
private fun Preview() {
    ProvisioningWifiScanStep(
        wifiNetworks = mockWifiNetworks,
        isProvisioning = false,
        isScanning = false,
        selectedWifi = mockWifiNetworks.first(),
        onNetworkSelected = {},
        onStartScanClicked = {},
        onSendConfigurationClicked = { _, _ -> }
    )
}


