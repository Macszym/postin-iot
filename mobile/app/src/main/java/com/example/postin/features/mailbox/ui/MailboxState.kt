package com.example.postin.features.mailbox.ui

import com.example.postin.features.mailbox.ui.model.MailboxDetailsUiModel
import com.example.postin.features.mailbox.ui.model.MailboxHistoryItemUiModel

data class MailboxState(
    val mailbox: MailboxDetailsUiModel,
    val history: List<MailboxHistoryItemUiModel> = emptyList(),
    val isHistoryLoading: Boolean = true,
    val isHistoryError: Boolean = false,
    val isRefreshing: Boolean = false,
    val editNameDialogState: EditNameDialogState? = null,
    val editIntervalDialogState: EditIntervalDialogState? = null,
    val isSaving: Boolean = false,
)

data class EditNameDialogState(
    val currentName: String,
)

data class EditIntervalDialogState(
    val currentIntervalSeconds: Int,
)