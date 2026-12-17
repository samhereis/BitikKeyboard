package com.shoktuk.shoktukkeyboard.project.feed

import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.shoktuk.shoktukkeyboard.MainActivity
import com.shoktuk.shoktukkeyboard.R

/** Receives Feed pushes. In the background Firebase shows them itself; here they are shown while the app is open, and the token is kept fresh. */
class FeedMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        FeedSession.init(this)
        FeedPush.onNewToken(this)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val note = message.notification ?: return
        FeedPush.init(this)
        if (!FeedPush.enabled || !FeedPush.hasPermission(this)) return
        FeedPush.ensureChannel(this)
        val open = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            message.data.forEach { (key, value) -> putExtra(key, value) }
        }
        val tap = PendingIntent.getActivity(this, (message.data["p"] ?: message.data["u"] ?: "").hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val built = NotificationCompat.Builder(this, FeedPush.CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(note.title)
            .setContentText(note.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(note.body))
            .setAutoCancel(true)
            .setContentIntent(tap)
            .build()
        getSystemService(android.app.NotificationManager::class.java).notify((message.data["p"] ?: message.data["u"] ?: "feed").hashCode(), built)
    }
}
