package com.example.postin.core.notifications

import android.app.NotificationManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.postin.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class PostInFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        Log.d(TAG, "New FCM token: $token")
        // TODO: Send token to backend when API is ready
    }

    override fun onMessageReceived(message: RemoteMessage) {
        Log.d(TAG, "Message received from: ${message.from}")

        // Handle notification payload (displayed automatically when app is in background)
        message.notification?.let { notification ->
            showNotification(
                title = notification.title ?: getString(R.string.app_name),
                body = notification.body ?: ""
            )
        }

        // Handle data payload for custom actions
        if (message.data.isNotEmpty()) {
            Log.d(TAG, "Message data: ${message.data}")
            val mailboxId = message.data["mailboxId"]
            val eventType = message.data["eventType"]
            // TODO: Deep link handling based on mailboxId/eventType
        }
    }

    private fun showNotification(title: String, body: String) {
        val notification = NotificationCompat.Builder(this, NotificationChannels.MAILBOX_EVENTS)
            .setSmallIcon(R.drawable.ic_notifications_fill)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    companion object {
        private const val TAG = "FCM"
    }
}
