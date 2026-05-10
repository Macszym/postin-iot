package com.example.postin.features.provisioning.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.postin.R
import com.example.postin.features.provisioning.domain.model.ProvisioningDevice
import com.example.postin.features.provisioning.ui.util.toRes
import com.example.postin.features.provisioning.ui.util.toSignalColor
import com.example.postin.features.provisioning.ui.util.toSignalStrength

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProvisioningDeviceItem(
    device: ProvisioningDevice,
    canConnect: Boolean,
    isConnecting: Boolean,
    onConnectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = device.address, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Crossfade(
                targetState = isConnecting,
            ) { isConnectingToDevice ->
                if (isConnectingToDevice) {
                    ContainedLoadingIndicator()
                } else {
                    FilledIconButton(
                        enabled = canConnect,
                        onClick = onConnectClick
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_bluetooth_connect),
                            contentDescription = "Connect to device"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RssiIcon(rssi: Int, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(R.drawable.ic_signal),
        tint = rssi.toSignalColor(),
        contentDescription = stringResource(
            R.string.signal_strength,
            stringResource(rssi.toSignalStrength().toRes()),
        ),
        modifier = Modifier.size(16.dp),
    )
}

