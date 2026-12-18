package com.shoktuk.shoktukkeyboard.project.feed

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.content.res.ResourcesCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.shoktuk.shoktukkeyboard.MainActivity
import com.shoktuk.shoktukkeyboard.R
import java.net.URL

/**
 * Receives Feed pushes (data only) and shows them like Threads does: `@name` as the title, what they did as the text, and the
 * person's own picture (their photo, or their symbols on their colour) as the round large icon.
 */
class FeedMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        FeedSession.init(this)
        FeedPush.onNewToken(this)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val title = data["t"] ?: return
        val text = data["b"] ?: return
        FeedPush.init(this)
        if (!FeedPush.enabled || !FeedPush.hasPermission(this)) return
        FeedPush.ensureChannel(this)
        val key = data["p"] ?: data["u"] ?: "feed"
        val open = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data.forEach { (k, v) -> putExtra(k, v) }
        }
        val tap = PendingIntent.getActivity(this, key.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = NotificationCompat.Builder(this, FeedPush.CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setAutoCancel(true)
            .setContentIntent(tap)
        avatarBitmap(this, data["u"] ?: key, data["at"], data["av"]?.toLongOrNull(), data["ac"]?.toIntOrNull())?.let { builder.setLargeIcon(it) }
        getSystemService(android.app.NotificationManager::class.java).notify(key.hashCode(), builder.build())
    }
}

/** The round picture of a person: a photo if they have one (downloaded here, off the main thread), else their symbols on their colour. */
private fun avatarBitmap(context: Context, userId: String, text: String?, version: Long?, color: Int?): Bitmap? {
    val size = 192
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val photo = if (version != null) runCatching { URL(FeedApi.avatarUrl(userId, version)).openStream().use { BitmapFactory.decodeStream(it) } }.getOrNull() else null
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (photo != null) {
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(Bitmap.createScaledBitmap(photo, size, size, true), 0f, 0f, paint)
        return out
    }
    paint.color = FeedTheme.sealColor(userId, color).toArgb()
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
    val symbols = text?.takeIf { it.isNotEmpty() }
    val label = symbols ?: FeedTheme.sealGlyph(userId)
    val factor = if (symbols != null && symbols.codePointCount(0, symbols.length) >= 2) 0.38f else 0.5f
    val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.WHITE
        textSize = size * factor
        textAlign = Paint.Align.CENTER
        typeface = runCatching { ResourcesCompat.getFont(context, R.font.zamanchak_2) }.getOrNull() ?: Typeface.DEFAULT
    }
    val metrics = glyph.fontMetrics
    canvas.drawText(label, size / 2f, size / 2f - (metrics.ascent + metrics.descent) / 2f, glyph)
    return out
}
