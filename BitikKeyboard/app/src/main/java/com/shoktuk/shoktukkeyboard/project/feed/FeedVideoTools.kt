package com.shoktuk.shoktukkeyboard.project.feed

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** A video ready to upload: an mp4 of at most 30 s and 11 MB, its size, its length and the still picture shown before it plays. */
class FeedPreparedVideo(val file: File, val width: Int, val height: Int, val milliseconds: Int, val poster: ByteArray, val preview: Bitmap)

@androidx.annotation.OptIn(UnstableApi::class)
object FeedVideoTools {
    const val MAX_MS = 30_000L
    private const val MAX_BYTES = 11_000_000L

    private class Probe(val durationMs: Long, val width: Int, val height: Int)

    private fun probe(retriever: MediaMetadataRetriever): Probe? {
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return null
        var w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: return null
        var h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: return null
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rotation == 90 || rotation == 270) { val t = w; w = h; h = t }
        return if (duration > 0 && w > 0 && h > 0) Probe(duration, w, h) else null
    }

    /** Cuts the video to 30 s and shrinks it (720p, then smaller if it is still too big), then takes its still picture. Null when it cannot be done. */
    suspend fun prepare(context: Context, uri: Uri): FeedPreparedVideo? {
        val source = withContext(Dispatchers.IO) {
            runCatching { MediaMetadataRetriever().use { it.setDataSource(context, uri); probe(it) } }.getOrNull()
        } ?: return null
        for ((shortSide, bitrate) in listOf(720 to 2_500_000, 540 to 1_400_000, 480 to 800_000)) {
            val out = File(context.cacheDir, "clip-${System.nanoTime()}.mp4")
            val done = runCatching {
                transcode(context, uri, out, minOf(source.durationMs, MAX_MS), if (minOf(source.width, source.height) > shortSide) shortSide else null, bitrate)
            }.isSuccess
            if (done && out.length() in 1..MAX_BYTES) finish(out)?.let { return it }
            out.delete()
        }
        // Shrinking did not work on this phone (an odd codec): a clip that is already an MP4, short and small enough goes up as it is.
        if (source.durationMs <= MAX_MS && context.contentResolver.getType(uri) == "video/mp4") {
            val copy = File(context.cacheDir, "clip-${System.nanoTime()}.mp4")
            val fits = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input -> copy.outputStream().use { input.copyTo(it) } }
                    copy.length() in 1..MAX_BYTES
                }.getOrDefault(false)
            }
            if (fits) finish(copy)?.let { return it }
            copy.delete()
        }
        return null
    }

    /** Transformer wants the thread it was made on to have a looper: the main thread. */
    private suspend fun transcode(context: Context, uri: Uri, out: File, durationMs: Long, shortSide: Int?, bitrate: Int) = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val item = MediaItem.Builder().setUri(uri)
                .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setEndPositionMs(durationMs).build()).build()
            val videoEffects = if (shortSide != null) listOf<Effect>(Presentation.createForShortSide(shortSide)) else emptyList()
            val edited = EditedMediaItem.Builder(item).setEffects(Effects(emptyList(), videoEffects)).build()
            val encoder = DefaultEncoderFactory.Builder(context)
                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(bitrate).build()).build()
            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(encoder)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) { if (cont.isActive) cont.resume(Unit) }
                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) { if (cont.isActive) cont.resumeWithException(exportException) }
                }).build()
            cont.invokeOnCancellation { transformer.cancel() }
            transformer.start(edited, out.absolutePath)
        }
    }

    private suspend fun finish(file: File): FeedPreparedVideo? = withContext(Dispatchers.IO) {
        runCatching {
            MediaMetadataRetriever().use { r ->
                r.setDataSource(file.absolutePath)
                val info = probe(r) ?: return@runCatching null
                val frame = r.getFrameAtTime(minOf(300L, info.durationMs / 2) * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return@runCatching null
                val scale = 720f / maxOf(frame.width, frame.height)
                val still = if (scale < 1f) Bitmap.createScaledBitmap(frame, (frame.width * scale).toInt().coerceAtLeast(1), (frame.height * scale).toInt().coerceAtLeast(1), true) else frame
                var quality = 80
                while (quality >= 30) {
                    val jpeg = ByteArrayOutputStream().also { still.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
                    if (jpeg.size <= 420_000) return@runCatching FeedPreparedVideo(file, info.width, info.height, info.durationMs.toInt(), jpeg, still)
                    quality -= 10
                }
                null
            }
        }.getOrNull()
    }

    fun clock(ms: Int): String {
        val total = ((ms + 500) / 1000).coerceAtLeast(0)
        return "%d:%02d".format(total / 60, total % 60)
    }
}

/** A post's video: the still picture with a play button; tapping plays it right there (streamed from the server). */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun FeedVideoView(video: FeedVideo) {
    val context = LocalContext.current
    var playing by remember(video.id) { mutableStateOf(false) }
    val ratio = if (video.h > 0) (video.w.toFloat() / video.h).coerceIn(0.56f, 1.78f) else 1f
    val frame = Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(max = 520.dp).aspectRatio(ratio).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
    if (playing) {
        val player = remember(video.id) { ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(FeedApi.videoUrl(video.id))); prepare(); playWhenReady = true } }
        DisposableEffect(player) { onDispose { player.release() } }
        AndroidView(factory = { PlayerView(it).apply { this.player = player } }, modifier = frame)
    } else {
        val width = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.roundToPx() }
        val poster = rememberRemoteBitmap(FeedApi.posterUrl(video.id), width, (width / ratio).toInt())
        Box(frame.clickable { playing = true }, contentAlignment = Alignment.Center) {
            if (poster != null) Image(poster.asImageBitmap(), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(32.dp), tint = Color.White)
            }
            Text(
                FeedVideoTools.clock(video.ms), Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 8.dp, vertical = 3.dp),
                color = Color.White, fontSize = 12.sp,
            )
        }
    }
}
