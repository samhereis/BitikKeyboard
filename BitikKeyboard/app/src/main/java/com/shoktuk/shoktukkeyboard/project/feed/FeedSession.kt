package com.shoktuk.shoktukkeyboard.project.feed

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.google.gson.Gson

/** Who is signed in. The token is the Worker's own session token (the server keeps no email or real name). */
object FeedSession {
    private const val PREFS = "FeedSession"
    private var prefs: android.content.SharedPreferences? = null

    var token by mutableStateOf<String?>(null); private set
    var user by mutableStateOf<FeedUser?>(null); private set

    val isSignedIn: Boolean get() = token != null

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        token = p.getString("token", null)
        user = p.getString("user", null)?.let { runCatching { Gson().fromJson(it, FeedUser::class.java) }.getOrNull() }
    }

    fun signedIn(token: String, user: FeedUser) {
        this.token = token; this.user = user
        prefs?.edit { putString("token", token); putString("user", Gson().toJson(user)) }
    }

    fun updateUser(user: FeedUser) {
        this.user = user
        prefs?.edit { putString("user", Gson().toJson(user)) }
    }

    fun signOut() {
        token = null; user = null
        prefs?.edit { clear() }
    }

    /** The server said the token is no good (expired or the account is gone): forget it. */
    fun handleUnauthorized() = signOut()
}
