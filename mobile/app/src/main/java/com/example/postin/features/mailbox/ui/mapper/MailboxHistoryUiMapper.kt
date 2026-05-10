package com.example.postin.features.mailbox.ui.mapper

import com.example.postin.R
import com.example.postin.core.common.UiText
import com.example.postin.core.model.common.MailboxEvent
import com.example.postin.core.model.common.MailboxEventType
import com.example.postin.features.mailbox.ui.model.MailboxHistoryItemUiModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

fun MailboxEvent.toHistoryUiModel(): MailboxHistoryItemUiModel {
    val (icon, isHighlight, isError) = when (type) {
        MailboxEventType.Delivery -> Triple(R.drawable.ic_mailbox_fill, true, false)
        MailboxEventType.Collection -> Triple(R.drawable.ic_mailbox_outline, false, false)
        MailboxEventType.Emptied -> Triple(R.drawable.ic_mailbox_outline, false, false)
        MailboxEventType.BatteryLow -> Triple(R.drawable.ic_battery_alert, false, true)
        MailboxEventType.Paired -> Triple(R.drawable.ic_bluetooth_connect, false, false)
        MailboxEventType.NameChanged -> Triple(R.drawable.ic_edit, false, false)
        MailboxEventType.IntervalChanged -> Triple(R.drawable.ic_schedule, false, false)
        MailboxEventType.LedChanged -> Triple(R.drawable.ic_light, false, false)
        MailboxEventType.Error -> Triple(R.drawable.ic_error, false, true)
    }

    val title = when (type) {
        MailboxEventType.Delivery -> UiText.StringResource(R.string.history_event_package_delivered)
        MailboxEventType.Collection -> UiText.StringResource(R.string.history_event_mail_collected)
        MailboxEventType.Emptied -> UiText.StringResource(R.string.history_event_mailbox_cleared)
        MailboxEventType.BatteryLow -> UiText.StringResource(R.string.history_event_battery_low)
        MailboxEventType.Paired -> UiText.StringResource(R.string.history_event_device_paired)
        MailboxEventType.NameChanged -> UiText.StringResource(R.string.history_event_name_changed)
        MailboxEventType.IntervalChanged -> UiText.StringResource(R.string.history_event_interval_changed)
        MailboxEventType.LedChanged -> UiText.StringResource(R.string.history_event_led_changed)
        MailboxEventType.Error -> UiText.StringResource(R.string.history_event_error)
    }

    val description = formatEventDetails(type, details?.previousValue, details?.newValue)
    val subtitle = formatEventTime(timestamp)

    return MailboxHistoryItemUiModel(
        id = id,
        title = title,
        description = description,
        subtitle = subtitle,
        icon = icon,
        isError = isError,
        isHighlight = isHighlight,
    )
}

private fun formatEventDetails(type: MailboxEventType, previousValue: Any?, newValue: Any?): String? {
    if (previousValue == null && newValue == null) return null

    return when (type) {
        MailboxEventType.NameChanged -> {
            if (previousValue != null && newValue != null) {
                "\"$previousValue\" → \"$newValue\""
            } else null
        }
        MailboxEventType.IntervalChanged -> {
            if (previousValue != null && newValue != null) {
                val prevSeconds = (previousValue as? Number)?.toLong() ?: return null
                val newSeconds = (newValue as? Number)?.toLong() ?: return null
                "${formatInterval(prevSeconds)} → ${formatInterval(newSeconds)}"
            } else null
        }
        MailboxEventType.LedChanged -> {
            val prev = previousValue as? Boolean
            val new = newValue as? Boolean
            if (prev != null && new != null) {
                val prevStr = if (prev) "On" else "Off"
                val newStr = if (new) "On" else "Off"
                "$prevStr → $newStr"
            } else null
        }
        else -> null
    }
}

private fun formatInterval(seconds: Long): String {
    return "${seconds}s"
}

private fun formatEventTime(instant: Instant): String {
    val now = Instant.now()
    val diffMinutes = ChronoUnit.MINUTES.between(instant, now)
    val diffHours = ChronoUnit.HOURS.between(instant, now)

    return when {
        diffMinutes < 1 -> "Just now"
        diffMinutes < 60 -> "$diffMinutes min ago"
        diffHours < 24 -> "$diffHours h ago"
        else -> formatEventDate(instant)
    }
}

private val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, hh:mm a")

private fun formatEventDate(instant: Instant): String {
    return instant.atZone(ZoneId.systemDefault()).format(dateFormatter)
}
