package com.shoktuk.shoktukkeyboard.project.feed

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import LocalizationManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.net.URLEncoder

/**
 * Push notifications (likes, replies, follows, mentions). The phone gets a token from Firebase, the Worker keeps it next to the
 * signed-in account, and sends a push when something happens. Nothing is asked until somebody has signed in and chosen a
 * username, and it can be switched off in Feed settings. Without `google-services.json` in the build, everything here does nothing.
 */
object FeedPush {
    const val CHANNEL = "feed"
    private const val PREFS = "FeedPush"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The switch in Feed settings (on by default; the system permission is still asked once). */
    var enabled by mutableStateOf(true); private set

    /** Where a tapped notification wants to go: what happened, the post, and who did it. Consumed by the Feed screen. */
    var pending by mutableStateOf<Triple<String, String?, String?>?>(null)

    private var prefs: android.content.SharedPreferences? = null
    private var app: Context? = null
    private var registeredToken: String? = null

    fun init(context: Context) {
        if (prefs != null) return
        app = context.applicationContext
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        enabled = prefs!!.getBoolean("enabled", true)
        registeredToken = prefs!!.getString("registered", null)
    }

    /** Firebase is only there when the build has its config file. */
    private fun available(context: Context): Boolean = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, FeedText.t(context, "notifications"), NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** True once, after signing in with a username, while the system permission has not been asked yet. */
    fun shouldAskPermission(context: Context): Boolean =
        enabled && Build.VERSION.SDK_INT >= 33 && !hasPermission(context) && prefs?.getBoolean("asked", false) != true

    fun markAsked() { prefs?.edit { putBoolean("asked", true) } }

    fun switchTo(value: Boolean) {
        enabled = value
        prefs?.edit { putBoolean("enabled", value) }
        if (value) register() else unregister()
    }

    /** Tells the Worker this phone's token (when signed in with a name, allowed and switched on). Safe to call as often as you like. */
    fun register() {
        val app = app ?: return
        if (!enabled || !FeedSession.isSignedIn || FeedSession.user?.username == null || !available(app) || !hasPermission(app)) {
            android.util.Log.i("FeedPush", "not registering: enabled=$enabled signedIn=${FeedSession.isSignedIn} name=${FeedSession.user?.username != null} firebase=${available(app)} permission=${hasPermission(app)}")
            return
        }
        ensureChannel(app)
        FirebaseMessaging.getInstance().token
            .addOnFailureListener { android.util.Log.w("FeedPush", "no Firebase token", it) }
            .addOnSuccessListener { token ->
                scope.launch {
                    runCatching {
                        FeedApi.send("PUT", "/devices", FeedEmpty::class.java, body = mapOf("token" to token, "platform" to "fcm", "lang" to language()), token = FeedSession.token)
                        registeredToken = token
                        prefs?.edit { putString("registered", token) }
                    }.onFailure { android.util.Log.w("FeedPush", "could not register the token", it) }
                }
            }
    }

    /** This phone no longer wants them (switched off, or signed out): the Worker forgets the token. Call before the session is cleared. */
    fun unregister() {
        val token = registeredToken ?: return
        val session = FeedSession.token
        registeredToken = null
        prefs?.edit { remove("registered") }
        if (session == null) return
        scope.launch { runCatching { FeedApi.send("DELETE", "/devices/" + URLEncoder.encode(token, "UTF-8"), FeedEmpty::class.java, token = session) } }
    }

    /** The account is gone (the Worker already dropped its devices): only forget the token here. */
    fun forget() { registeredToken = null; prefs?.edit { remove("registered") } }

    /** Firebase gave this phone a new token. */
    fun onNewToken(context: Context) { init(context); register() }

    /** A tapped notification: its extras say where to go. */
    fun open(kind: String?, postId: String?, userId: String?) { if (kind != null) pending = Triple(kind, postId, userId) }
}

/** The app language as the Worker knows it (`ky_latin`, `en`, `tr`; it falls back to English for the rest). */
private fun language(): String = LocalizationManager.currentLanguage.code
