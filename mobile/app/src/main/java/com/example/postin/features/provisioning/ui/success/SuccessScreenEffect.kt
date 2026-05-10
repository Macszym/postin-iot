package com.example.postin.features.provisioning.ui.success

import com.example.postin.core.common.UiText

sealed interface SuccessScreenEffect {
    data class ShowSnackbar(val message: UiText) : SuccessScreenEffect
}
