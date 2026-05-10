package com.example.postin.features.provisioning.ui.proof

sealed interface ProofScreenAction {
    data class SubmitProof(val proof: String?) : ProofScreenAction
    data object Reset : ProofScreenAction
}
