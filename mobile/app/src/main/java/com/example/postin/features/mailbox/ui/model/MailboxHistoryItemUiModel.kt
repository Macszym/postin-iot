package com.example.postin.features.mailbox.ui.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.postin.core.common.UiText

@Immutable
data class MailboxHistoryItemUiModel(
    val id: String,
    val title: UiText,
    val description: String? = null,
    val subtitle: String,
    @DrawableRes val icon: Int,
    val isError: Boolean,
    val isHighlight: Boolean
)
