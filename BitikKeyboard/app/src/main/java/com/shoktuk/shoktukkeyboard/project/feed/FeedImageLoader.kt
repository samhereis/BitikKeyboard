package com.shoktuk.shoktukkeyboard.project.feed

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import java.io.File
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * The Feed's pictures. A picture is fetched once however many rows ask for it, kept on disk (a URL's picture never changes) for
 * as long as a post can live, and decoded no larger than the frame it is shown in.
 */
private object FeedImageLoader {
    private const val DISK_BYTES = 60L * 1024 * 1024
    private const val LIFETIME = 3L * 24 * 60 * 60 * 1000  // nothing of a post outlives it on the phone either

    val memory = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(4))
    private val running = ConcurrentHashMap<String, Deferred<Bitmap?>>()
    @Volatile private var trimmed = false

    fun key(url: String, width: Int, height: Int) = "$url|${width}x$height"

    suspend fun load(context: Context, url: String, width: Int, height: Int): Bitmap? {
        val key = key(url, width, height)
        memory.get(key)?.let { return it }
        // A row scrolled away stops waiting, but the download goes on and is there when it comes back.
        val job = running.getOrPut(key) {
            scope.async {
                try {
                    runCatching { decode(file(context, url), width, height) }.getOrNull()?.also { memory.put(key, it) }
                } finally {
                    running.remove(key)
                }
            }
        }
        return job.await()
    }

    private fun file(context: Context, url: String): File {
        val folder = File(context.cacheDir, "feed-images").apply { mkdirs() }
        if (!trimmed) { trimmed = true; trim(folder) }
        val name = MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
        val file = File(folder, name)
        if (file.length() > 0) return file
        val part = File.createTempFile(name, ".part", folder)
        try {
            val connection = URL(url).openConnection().apply { connectTimeout = 20_000; readTimeout = 20_000 }
            connection.getInputStream().use { input -> part.outputStream().use { input.copyTo(it) } }
            part.renameTo(file)
        } finally {
            part.delete()
        }
        return file
    }

    private fun trim(folder: File) {
        val oldest = System.currentTimeMillis() - LIFETIME
        var total = 0L
        folder.listFiles()?.sortedByDescending { it.lastModified() }?.forEach {
            total += it.length()
            if (it.lastModified() < oldest || total > DISK_BYTES) it.delete()
        }
    }

    /** Scaled while it is decoded so that it just covers a [width] x [height] frame (never enlarged). */
    private fun decode(file: File, width: Int, height: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) { file.delete(); return null }
        val scale = maxOf(width.toFloat() / bounds.outWidth, height.toFloat() / bounds.outHeight)
        val options = BitmapFactory.Options()
        if (scale < 1f) {
            var sample = 1
            while (scale * sample * 2 <= 1f) sample *= 2
            options.inSampleSize = sample
            options.inScaled = true
            options.inDensity = 10_000
            options.inTargetDensity = (10_000 * scale * sample).toInt().coerceAtLeast(1)
        }
        return BitmapFactory.decodeFile(file.path, options)?.also { it.density = Bitmap.DENSITY_NONE }
    }
}

/** The picture at [url] for a frame of [width] x [height] pixels; null while loading or if it failed. */
@Composable
fun rememberRemoteBitmap(url: String, width: Int, height: Int): Bitmap? {
    val context = LocalContext.current.applicationContext
    // Keyed on the address: a row that is reused for another post never shows the previous one's picture.
    var bitmap by remember(url, width, height) { mutableStateOf(FeedImageLoader.memory.get(FeedImageLoader.key(url, width, height))) }
    LaunchedEffect(url, width, height) { if (bitmap == null) bitmap = FeedImageLoader.load(context, url, width, height) }
    return bitmap
}
