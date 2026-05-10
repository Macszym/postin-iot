package com.example.postin.features.provisioning.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.postin.core.designsystem.components.buttons.PostInButton
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.features.provisioning.domain.model.WifiNetwork
import com.example.postin.features.provisioning.mocks.mockWifiNetworks

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WifiConfigBottomSheet(
    wifiNetwork: WifiNetwork,
    onDismiss: () -> Unit,
    onSendConfiguration: (String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val wifiPasswordState = rememberTextFieldState("aha123456")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Connect to Wi-Fi: ${wifiNetwork.ssid}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(vertical = Spacing.xs),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedSecureTextField(
                state = wifiPasswordState,
                label = { Text("Wi-Fi Password") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
            PostInButton(
                text = "Send configuration",
                onClick = {
                    onSendConfiguration(
                        wifiNetwork.ssid,
                        wifiPasswordState.text.toString()
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview
@Composable
private fun WifiConfigBottomSheetPreview() {
    WifiConfigBottomSheet(
        wifiNetwork = mockWifiNetworks.first(),
        onDismiss = {},
        onSendConfiguration = { _, _ -> }
    )
}