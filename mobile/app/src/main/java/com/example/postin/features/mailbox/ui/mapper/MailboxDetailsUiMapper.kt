package com.example.postin.features.mailbox.ui.mapper

import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.core.model.common.Mailbox
import com.example.postin.core.ui.util.formatRelativeTime
import com.example.postin.features.mailbox.ui.model.MailboxDetailsUiModel

fun Mailbox.toDetailsUiModel(): MailboxDetailsUiModel {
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

    return MailboxDetailsUiModel(
        id = id,
        mailboxName = name,
        icon = mainIcon,
        statusText = statusText,
        isBoxFull = isFull,
        lastUpdateText = timeText,
        lastSeenInstant = status.lastSeen,
        batteryIcon = batteryIcon,
        isBatteryLow = status.isBatteryLow,
        temperature = status.temperature,
        humidity = status.humidity,
        intervalSeconds = config.interval,
        ledEnabled = config.led,
    )
}
