package com.example.postin.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val MAILBOX_EVENTS = "mailbox_events"

    fun createChannels(context: Context) {
        val channel = NotificationChannel(
            MAILBOX_EVENTS,
            "Mailbox Events",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications for mailbox deliveries and events"
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}
