package com.example.postin.features.provisioning.ui.proof

import com.example.postin.core.common.UiText

sealed interface ProofScreenEffect {
    data class ShowSnackbar(val message: UiText) : ProofScreenEffect
    data object SessionEstablished : ProofScreenEffect
}
