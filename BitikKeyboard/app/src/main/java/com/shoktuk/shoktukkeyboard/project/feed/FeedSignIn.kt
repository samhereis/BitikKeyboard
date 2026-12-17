package com.shoktuk.shoktukkeyboard.project.feed

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.MessageDigest
import java.security.SecureRandom

/** Signing in: Google through the system account picker, Apple through Apple's web page in a browser tab. Both end in an ID token that the Worker checks. */
object FeedSignIn {
    private const val PREFS = "FeedSignInState"

    /** Set while a sign-in is running, so the screen can show a spinner. */
    var busy by mutableStateOf(false); private set

    /** What went wrong the last time, for the screen to show (cleared by the next try). */
    var error by mutableStateOf<Throwable?>(null)

    val googleAvailable get() = FeedConfig.googleWebClientId.isNotEmpty()
    val appleAvailable get() = FeedConfig.appleServicesId.isNotEmpty()

    private fun randomText(bytes: Int): String = ByteArray(bytes).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
    private fun sha256Hex(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    private tailrec fun Context.activity(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.activity(); else -> null }

    suspend fun withGoogle(context: Context) {
        val activity = context.activity() ?: return
        error = null; busy = true
        try {
            val nonce = randomText(16)
            val option = GetSignInWithGoogleOption.Builder(FeedConfig.googleWebClientId).setNonce(nonce).build()
            val result = CredentialManager.create(activity).getCredential(activity, GetCredentialRequest(listOf(option)))
            val credential = result.credential
            if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) throw FeedApiError.Server
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            finish("/auth/google", mapOf("idToken" to idToken, "nonce" to nonce))
        } catch (e: GetCredentialCancellationException) {
            // The person closed the picker: nothing to show.
        } catch (e: GetCredentialException) {
            error = FeedApiError.Server
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e as? FeedApiError ?: FeedApiError.Server
        } finally {
            busy = false
        }
    }

    /** Opens Apple's sign-in page in a browser tab. The answer comes back through [handleIntent]. */
    fun startApple(context: Context) {
        error = null
        val raw = randomText(16)
        val state = randomText(8)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString("nonce", raw); putString("state", state) }
        val url = Uri.parse("https://appleid.apple.com/auth/authorize").buildUpon()
            .appendQueryParameter("client_id", FeedConfig.appleServicesId)
            .appendQueryParameter("redirect_uri", "${FeedConfig.apiBaseUrl}/auth/apple/callback")
            .appendQueryParameter("response_type", "code id_token")
            .appendQueryParameter("response_mode", "form_post")
            .appendQueryParameter("scope", "")
            .appendQueryParameter("state", state)
            // Apple's token carries this text as it is; the Worker compares it with the SHA-256 of the raw nonce.
            .appendQueryParameter("nonce", sha256Hex(raw))
            .build()
        busy = true
        CustomTabsIntent.Builder().build().launchUrl(context, url)
    }

    /** The result of Apple's page, handed back by the browser as bitikkeyboard://apple?id_token=... Returns true if the intent was one. */
    suspend fun handleIntent(context: Context, intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        if (data.scheme != "bitikkeyboard" || data.host != "apple") return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString("nonce", null)
        val state = prefs.getString("state", null)
        prefs.edit { clear() }
        val token = data.getQueryParameter("id_token")
        if (token == null || raw == null || data.getQueryParameter("state") != state) { busy = false; return true }
        try {
            finish("/auth/apple", mapOf("identityToken" to token, "nonce" to raw))
        } finally {
            busy = false
        }
        return true
    }

    private suspend fun finish(path: String, body: Map<String, Any?>) {
        try {
            val response = FeedApi.send("POST", path, FeedAuthResponse::class.java, body = body)
            FeedSession.signedIn(response.token, response.user)
        } catch (e: FeedApiError) {
            error = e
        }
    }
}
