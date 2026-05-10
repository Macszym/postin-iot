package com.example.postin.features.mailbox.ui.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.postin.core.common.UiText
import java.time.Instant

@Immutable
data class MailboxDetailsUiModel(
    val id: String,
    val mailboxName: String,
    @DrawableRes val icon: Int,
    val statusText: UiText,
    val lastUpdateText: String,
    val lastSeenInstant: Instant,
    @DrawableRes val batteryIcon: Int,
    val isBatteryLow: Boolean,
    val isBoxFull: Boolean,
    val temperature: Double,
    val humidity: Double,
    val intervalSeconds: Int,
    val ledEnabled: Boolean,
)
