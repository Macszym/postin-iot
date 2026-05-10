package com.example.postin.features.provisioning.domain.model

import androidx.annotation.StringRes
import com.example.postin.R

enum class ProvisioningStep(@StringRes val title: Int) {
    Scan(R.string.provisioning_step_scan),
    Proof(R.string.provisioning_step_proof),
    Wifi(R.string.provisioning_step_wifi_scan),
    Success(R.string.provisioning_step_success),
}
