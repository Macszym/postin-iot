package com.example.postin.features.provisioning.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.postin.core.designsystem.theme.Spacing
import com.example.postin.core.ui.preview.PostInPreview
import com.example.postin.features.provisioning.domain.model.ProvisioningDevice
import com.example.postin.features.provisioning.mocks.mockProvisioningDevices

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProvisioningDevicesList(
    devices: List<ProvisioningDevice>,
    isScanning: Boolean,
    connectingDevice: ProvisioningDevice?,
    onConnectToDeviceClicked: (ProvisioningDevice) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
    ) {
        stickyHeader {
            Surface(
                modifier = Modifier.fillMaxWidth()
            ) {
                ScanningProgressIndicator(
                    isScanning = isScanning,
                    modifier = Modifier.padding(vertical = Spacing.md)
                )
            }
        }
        itemsIndexed(
            items = devices,
            key = { index, device -> device.address },
        ) { index, device ->
            ProvisioningDeviceItem(
                device = device,
                canConnect = connectingDevice == null && !isScanning,
                isConnecting = device.address == connectingDevice?.address,
                onConnectClick = {
                    onConnectToDeviceClicked(device)
                },
                modifier = Modifier.animateItem()
            )
            if (index < devices.size - 1) {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    PostInPreview {
        ProvisioningDevicesList(
            devices = mockProvisioningDevices,
            isScanning = false,
            connectingDevice = null,
            onConnectToDeviceClicked = {}
        )
    }
}