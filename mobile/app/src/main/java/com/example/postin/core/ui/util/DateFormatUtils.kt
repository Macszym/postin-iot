package com.example.postin.core.ui.util

import java.time.Instant
import java.time.temporal.ChronoUnit

fun formatRelativeTime(instant: Instant): String {
    val now = Instant.now()
    val diffMinutes = ChronoUnit.MINUTES.between(instant, now)
    val diffHours = ChronoUnit.HOURS.between(instant, now)
    val diffDays = ChronoUnit.DAYS.between(instant, now)

    return when {
        diffMinutes < 1 -> "Just now"
        diffMinutes < 60 -> "$diffMinutes min ago"
        diffHours < 24 -> "$diffHours h ago"
        diffDays == 1L -> "Yesterday"
        else -> "$diffDays days ago"
    }
}
