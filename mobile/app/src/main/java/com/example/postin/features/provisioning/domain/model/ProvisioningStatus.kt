package com.example.postin.features.provisioning.domain.model

sealed interface ProvisioningStatus {
    object Connected : ProvisioningStatus
    object Failed : ProvisioningStatus
    object Provisioning : ProvisioningStatus
    object Success : ProvisioningStatus
    object Disconnected : ProvisioningStatus
    object InitializingSession : ProvisioningStatus
    object SessionEstablished : ProvisioningStatus
    object WifiConfigSent : ProvisioningStatus
    object WifiConfigApplied : ProvisioningStatus
}