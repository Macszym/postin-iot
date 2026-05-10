package com.example.postin.features.provisioning.ui.success

sealed interface SuccessScreenAction {
    data object Finish : SuccessScreenAction
    data object PairAnother : SuccessScreenAction
}
