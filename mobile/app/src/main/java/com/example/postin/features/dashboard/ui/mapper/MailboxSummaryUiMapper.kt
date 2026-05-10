package com.example.postin.features.dashboard.ui.mapper

import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.core.model.common.Mailbox
import com.example.postin.core.ui.util.formatRelativeTime
import com.example.postin.features.dashboard.ui.model.MailboxSummaryUiModel

fun Mailbox.toSummaryUiModel(): MailboxSummaryUiModel {
    val isFull = status.isBoxFull

    val mainIcon = if (isFull) {
        R.drawable.ic_mailbox_fill
    } else {
        R.drawable.ic_mailbox_outline
    }

    val statusText = if (isFull) {
        UiText.StringResource(R.string.status_new_delivery)
    } else {
        UiText.StringResource(R.string.status_empty)
    }

    val timeText = formatRelativeTime(status.lastSeen)

    val batteryIcon = if (status.isBatteryLow) {
        R.drawable.ic_battery_alert
    } else {
        R.drawable.ic_battery_normal
    }

    return MailboxSummaryUiModel(
        id = id,
        name = name,
        icon = mainIcon,
        statusText = statusText,
        isHighlighted = isFull,
        timeAgoText = timeText,
        batteryIcon = batteryIcon,
        isBatteryLow = status.isBatteryLow,
    )
}
