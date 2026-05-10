package com.example.postin.features.mailbox.ui.model

import com.example.postin.R
import com.example.postin.core.common.UiText
import java.time.Instant

val mockMailboxHistory = listOf(
    MailboxHistoryItemUiModel(
        id = "1",
        title = UiText.StringResource(R.string.history_event_package_delivered),
        subtitle = "Today, 10:45 AM",
        icon = R.drawable.ic_mailbox_fill,
        isError = false,
        isHighlight = true
    ),
    MailboxHistoryItemUiModel(
        id = "2",
        title = UiText.StringResource(R.string.history_event_mailbox_cleared),
        subtitle = "Yesterday, 06:20 PM",
        icon = R.drawable.ic_mailbox_outline,
        isError = false,
        isHighlight = false
    ),
    MailboxHistoryItemUiModel(
        id = "3",
        title = UiText.StringResource(R.string.history_event_battery_low),
        subtitle = "May 15, 08:00 PM",
        icon = R.drawable.ic_battery_alert,
        isError = true,
        isHighlight = false,
    ),
    MailboxHistoryItemUiModel(
        id = "4",
        title = UiText.StringResource(R.string.history_event_device_paired),
        subtitle = "Jan 01, 12:00 PM",
        icon = R.drawable.ic_bluetooth_connect,
        isError = false,
        isHighlight = false
    )
)

val mockMailboxDetailsFull = MailboxDetailsUiModel(
    id = "mock-mailbox-1",
    mailboxName = "Home Mailbox",
    icon = R.drawable.ic_mailbox_fill,
    statusText = UiText.StringResource(R.string.status_new_delivery),
    lastUpdateText = "Updated: 5 min ago",
    lastSeenInstant = Instant.now(),
    batteryIcon = R.drawable.ic_battery_normal,
    isBoxFull = true,
    isBatteryLow = false,
    temperature = 22.5,
    humidity = 45.0,
    intervalSeconds = 300,
    ledEnabled = true,
)

val mockMailboxDetailsEmpty = MailboxDetailsUiModel(
    id = "mock-mailbox-2",
    mailboxName = "Home Mailbox",
    icon = R.drawable.ic_mailbox_outline,
    statusText = UiText.StringResource(R.string.status_empty),
    lastUpdateText = "Updated: 5 min ago",
    lastSeenInstant = Instant.now(),
    batteryIcon = R.drawable.ic_battery_normal,
    isBoxFull = false,
    isBatteryLow = false,
    temperature = 18.0,
    humidity = 50.0,
    intervalSeconds = 300,
    ledEnabled = false,
)
