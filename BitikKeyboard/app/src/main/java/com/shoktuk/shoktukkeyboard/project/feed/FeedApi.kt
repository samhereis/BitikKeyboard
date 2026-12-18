package com.shoktuk.shoktukkeyboard.project.feed

import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Why a request failed; [Rejected.code] is the server's short reason (e.g. "bad_script", "name_taken"). */
sealed class FeedApiError(message: String) : Exception(message) {
    object Unauthorized : FeedApiError("unauthorized")
    object RateLimited : FeedApiError("rate_limited")
    object Offline : FeedApiError("offline")
    object Server : FeedApiError("server")
    class Rejected(val code: String) : FeedApiError(code)
}

/** Thin client for the Cloudflare Worker. No state: the caller passes the session token. */
object FeedApi {
    val gson = Gson()

    /** Sends a request and reads the answer as [T]. [body] is sent as JSON (null values are sent as null). */
    suspend fun <T> send(
        method: String,
        path: String,
        type: Class<T>,
        query: Map<String, String> = emptyMap(),
        body: Map<String, Any?>? = null,
        token: String? = null,
        /** A file instead of JSON (a photo), with its content type. */
        file: ByteArray? = null,
        fileType: String = "image/jpeg",
        /** Milliseconds to wait for the answer; a video upload needs more than the usual 20 s. */
        timeoutMs: Int = 20_000,
    ): T = withContext(Dispatchers.IO) {
        val queryText = if (query.isEmpty()) "" else "?" + query.entries.joinToString("&") { "${it.key}=${URLEncoder.encode(it.value, "UTF-8")}" }
        val connection = try {
            URL(FeedConfig.apiBaseUrl + path + queryText).openConnection() as HttpURLConnection
        } catch (e: IOException) { throw FeedApiError.Offline }
        try {
            connection.requestMethod = method
            connection.connectTimeout = 20_000
            connection.readTimeout = timeoutMs
            connection.setRequestProperty("Accept", "application/json")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            if (file != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", fileType)
                connection.setFixedLengthStreamingMode(file.size) // a video is not copied into memory a second time
                connection.outputStream.use { it.write(file) }
            } else if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                val json = JsonObject().also { o -> body.forEach { (k, v) -> when (v) { null -> o.add(k, com.google.gson.JsonNull.INSTANCE); is Number -> o.addProperty(k, v); is Boolean -> o.addProperty(k, v); else -> o.addProperty(k, v.toString()) } } }
                connection.outputStream.use { it.write(json.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = try { connection.responseCode } catch (e: IOException) { throw FeedApiError.Offline }
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            when (status) {
                in 200..299 -> gson.fromJson(text.ifEmpty { "{}" }, type)
                401 -> throw FeedApiError.Unauthorized
                429 -> throw FeedApiError.RateLimited
                in 400..499 -> throw FeedApiError.Rejected(runCatching { gson.fromJson(text, JsonObject::class.java).get("error").asString }.getOrDefault("rejected"))
                else -> throw FeedApiError.Server
            }
        } finally {
            connection.disconnect()
        }
    }

    fun avatarUrl(userId: String, version: Long) = "${FeedConfig.apiBaseUrl}/users/$userId/avatar?v=$version"
    fun imageUrl(id: String) = "${FeedConfig.apiBaseUrl}/images/$id"
    fun videoUrl(id: String) = "${FeedConfig.apiBaseUrl}/videos/$id"
    fun posterUrl(id: String) = "${FeedConfig.apiBaseUrl}/videos/$id/poster"
}
