package com.example.postin.features.dashboard.ui.model

import com.example.postin.R
import com.example.postin.core.common.UiText

val mockMailboxSummary = listOf(
    MailboxSummaryUiModel(
        id = "1",
        name = "Home Mailbox",
        icon = R.drawable.ic_mailbox_fill,
        statusText = UiText.StringResource(R.string.status_new_delivery),
        isHighlighted = true,
        timeAgoText = "15 min ago",
        batteryIcon = R.drawable.ic_battery_normal,
        isBatteryLow = false,
    ),
    MailboxSummaryUiModel(
        id = "2",
        name = "Office Box",
        icon = R.drawable.ic_mailbox_outline,
        statusText = UiText.StringResource(R.string.status_empty),
        isHighlighted = false,
        timeAgoText = "Yesterday",
        batteryIcon = R.drawable.ic_battery_normal,
        isBatteryLow = false,
    ),
    MailboxSummaryUiModel(
        id = "3",
        name = "Front Gate",
        icon = R.drawable.ic_mailbox_outline,
        statusText = UiText.StringResource(R.string.status_empty),
        isHighlighted = false,
        timeAgoText = "3 days ago",
        batteryIcon = R.drawable.ic_battery_alert,
        isBatteryLow = true,
    )
)
