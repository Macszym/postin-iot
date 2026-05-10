package com.example.postin.features.provisioning.ui.scan

import com.example.postin.features.provisioning.domain.model.ProvisioningDevice

data class ScanState(
    val devices: List<ProvisioningDevice> = emptyList(),
    val isScanning: Boolean = false,
    val connectingDevice: ProvisioningDevice? = null,
)
