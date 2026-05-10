package com.example.postin.features.dashboard.ui.model

import androidx.annotation.DrawableRes
import com.example.postin.core.common.UiText

data class MailboxSummaryUiModel(
    val id: String,
    val name: String,
    @DrawableRes val icon: Int,
    val statusText: UiText,
    val isHighlighted: Boolean,
    val timeAgoText: String,
    @DrawableRes val batteryIcon: Int,
    val isBatteryLow: Boolean,
)
