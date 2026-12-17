package com.shoktuk.shoktukkeyboard.project.feed

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** A photo ready to upload: a JPEG small enough for the server (450 KB at most), and its size in pixels. */
class FeedPreparedPhoto(val jpeg: ByteArray, val width: Int, val height: Int, val preview: Bitmap)

object FeedImageTools {
    /** The middle square of the photo, 512 px, as a JPEG under 90 KB (the server takes up to 100 KB). */
    suspend fun squareAvatar(context: android.content.Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 512) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return@runCatching null
            val side = minOf(decoded.width, decoded.height)
            val cropped = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
            val square = if (side != 512) Bitmap.createScaledBitmap(cropped, 512, 512, true) else cropped
            var quality = 85
            while (quality >= 30) {
                val out = ByteArrayOutputStream()
                square.compress(Bitmap.CompressFormat.JPEG, quality, out)
                if (out.size() <= 90_000) return@runCatching out.toByteArray()
                quality -= 10
            }
            null
        }.getOrNull()
    }

    private const val MAX_BYTES = 440 * 1024

    suspend fun prepare(context: android.content.Context, uri: Uri): FeedPreparedPhoto? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var longSide = 1600
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= longSide) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return@runCatching null
            var bitmap = decoded
            while (true) {
                val scale = longSide.toFloat() / maxOf(bitmap.width, bitmap.height)
                if (scale < 1f) bitmap = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true)
                var quality = 85
                while (quality >= 40) {
                    val out = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    if (out.size() <= MAX_BYTES) return@runCatching FeedPreparedPhoto(out.toByteArray(), bitmap.width, bitmap.height, bitmap)
                    quality -= 15
                }
                longSide = (longSide * 0.8f).toInt()
                if (longSide < 300) return@runCatching null
            }
            @Suppress("UNREACHABLE_CODE") null
        }.getOrNull()
    }
}

/** Writing a new bitme: the words, more parts for a thread, and up to four photos. */
@Composable
fun FeedComposePage(store: FeedStore, nav: FeedNav) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    val more = remember { mutableStateListOf<String>() }
    val photos = remember { mutableStateListOf<FeedPreparedPhoto>() }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
        scope.launch { uris.forEach { if (photos.size < 4) FeedImageTools.prepare(context, it)?.let(photos::add) } }
    }
    val allText = listOf(text) + more
    val bad = allText.flatMap { FeedScript.disallowed(it) }.distinct()
    val canPost = !busy && bad.isEmpty() && (text.isNotBlank() || photos.isNotEmpty()) && more.all { it.isNotBlank() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(nav.back) { Text(ft("cancel"), style = feedStyle()) }
            Spacer(Modifier.weight(1f))
            Button(enabled = canPost, onClick = {
                busy = true; error = null
                scope.launch {
                    try {
                        val ids = photos.map { store.uploadImage(it.jpeg, it.width, it.height).id }
                        store.publish(context, text.trim(), imageIds = ids, more = more.map { it.trim() })
                        nav.back()
                    } catch (e: Exception) { error = FeedText.message(context, e) }
                    busy = false
                }
            }) { Text(ft("post"), style = feedStyle()) }
        }
        Text(ft("compose"), style = feedStyle(MaterialTheme.typography.titleMedium), modifier = Modifier.padding(vertical = 8.dp))
        PartField(text, { text = it.take(FeedConfig.maxPostLength) }, ft("placeholder"), minLines = 5)
        more.forEachIndexed { i, part ->
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f)) { PartField(part, { more[i] = it.take(FeedConfig.maxPostLength) }, ft("addAnotherReply"), minLines = 3) }
                IconButton({ more.removeAt(i) }) { Icon(Icons.Filled.Close, ft("delete")) }
            }
        }
        if (more.size + 1 < FeedConfig.maxThreadParts) TextButton({ more.add("") }) { Text(ft("addToThread"), style = feedStyle()) }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            photos.forEachIndexed { i, p ->
                Box {
                    Image(p.preview.asImageBitmap(), null, Modifier.size(84.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                    IconButton({ photos.removeAt(i) }, Modifier.align(Alignment.TopEnd).size(28.dp)) { Icon(Icons.Filled.Close, ft("delete")) }
                }
            }
            if (photos.size < 4) IconButton({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.size(84.dp)) {
                Icon(Icons.Outlined.AddPhotoAlternate, ft("addPhoto"), Modifier.size(32.dp))
            }
        }
        if (bad.isNotEmpty()) Text(ft("notAllowed", bad.joinToString(" ")) + "\n" + ft("rule"), Modifier.padding(top = 8.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error)
        error?.let { Text(it, Modifier.padding(top = 8.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun PartField(value: String, onChange: (String) -> Unit, placeholder: String, minLines: Int) {
    androidx.compose.material3.TextField(
        value, onChange, Modifier.fillMaxWidth(), minLines = minLines,
        colors = androidx.compose.material3.TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, disabledContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        ),
        textStyle = TextStyle(fontFamily = FeedFont.post, fontSize = MaterialTheme.typography.bodyLarge.fontSize, color = MaterialTheme.colorScheme.onSurface),
        placeholder = { Text(placeholder, style = feedStyle()) },
        supportingText = { Text("${value.length}/${FeedConfig.maxPostLength}", style = feedStyle(MaterialTheme.typography.labelSmall)) },
    )
}

/** The reply bar at the bottom of a post page. */
@Composable
fun FeedReplyBar(post: FeedPost, store: FeedStore, onPosted: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val bad = FeedScript.disallowed(text)
    Column {
        if (bad.isNotEmpty()) Text(ft("notAllowed", bad.joinToString(" ")), Modifier.padding(horizontal = 16.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error)
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                text, { text = it.take(FeedConfig.maxPostLength) }, Modifier.weight(1f), maxLines = 4,
                textStyle = TextStyle(fontFamily = FeedFont.post, color = MaterialTheme.colorScheme.onSurface),
                placeholder = { Text(ft("replyBar", post.authorName), style = feedStyle()) },
            )
            Spacer(Modifier.width(8.dp))
            Button(enabled = !busy && text.isNotBlank() && bad.isEmpty(), onClick = {
                busy = true
                scope.launch {
                    try { store.publish(context, text.trim(), parentId = post.id); text = ""; onPosted() }
                    catch (e: Exception) { android.widget.Toast.makeText(context, FeedText.message(context, e), android.widget.Toast.LENGTH_SHORT).show() }
                    busy = false
                }
            }) { Text(ft("post"), style = feedStyle()) }
        }
    }
}
