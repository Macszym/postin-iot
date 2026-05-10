package com.example.postin.features.dashboard.ui

import com.example.postin.core.model.common.PairDeviceResult
import com.example.postin.features.dashboard.ui.model.MailboxSummaryUiModel

data class DashboardState(
    val mailboxes: List<MailboxSummaryUiModel> = emptyList(),
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val isFabMenuExpanded: Boolean = false,
    val pairByMacState: PairByMacState? = null,
)

data class PairByMacState(
    val isSubmitting: Boolean = false,
    val result: PairDeviceResult? = null,
    val macError: String? = null,
    val generalError: String? = null,
)