package com.example.postin.features.provisioning.ui.wifi

import com.example.postin.core.common.UiText

sealed interface WifiScreenEffect {
    data class ShowSnackbar(val message: UiText) : WifiScreenEffect
    data object ProvisioningSuccess : WifiScreenEffect
}
