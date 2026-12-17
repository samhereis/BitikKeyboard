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
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.outlined.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.imePadding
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
fun FeedComposePage(store: FeedStore, nav: FeedNav, page: FeedPage.Compose = FeedPage.Compose()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val parent = page.parent
    var text by remember { mutableStateOf(page.draft) }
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

    val me = FeedSession.user
    val ink = MaterialTheme.colorScheme.onSurface
    FeedSheet(ft(if (parent == null) "compose" else "reply"), onClose = nav.back) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            // A reply: what it answers is shown above, its avatar joined to yours by a line (like Threads).
            if (parent != null) Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
                Column(Modifier.width(44.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    FeedAvatar(parent.userId, 44.dp, parent.avatarText, parent.avatarVersion, parent.avatarColor)
                    Box(Modifier.padding(top = 4.dp, bottom = 4.dp).width(2.dp).weight(1f).background(ink.copy(alpha = 0.15f)))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).padding(bottom = 12.dp)) {
                    Text(parent.authorName, style = feedStyle(MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.SemiBold))
                    if (parent.text.isNotEmpty()) FeedWordText(parent.text, size = 15.sp, profile = parent.scriptProfile)
                }
            }
            Row(verticalAlignment = Alignment.Top) {
                if (me != null) FeedAvatar(me.id, 44.dp, me.avatarText, me.avatarVersion, me.avatarColor)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(me?.username ?: "", style = feedStyle(MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.SemiBold))
                    PartField(text, { text = it.take(FeedConfig.maxPostLength) }, if (parent == null) ft("placeholder") else ft("replyToPlaceholder", parent.authorName), minLines = 4)
                    more.forEachIndexed { i, part ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(Modifier.weight(1f)) { PartField(part, { more[i] = it.take(FeedConfig.maxPostLength) }, ft("addAnotherReply"), minLines = 2) }
                            IconButton({ more.removeAt(i) }) { Icon(Icons.Filled.Close, ft("delete")) }
                        }
                    }
                    if (more.size + 1 < FeedConfig.maxThreadParts) TextButton({ more.add("") }) { Text(ft("addToThread"), style = feedStyle()) }
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        photos.forEachIndexed { i, p ->
                            Box {
                                Image(p.preview.asImageBitmap(), null, Modifier.size(84.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                                Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(24.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).clickable { photos.removeAt(i) }, contentAlignment = Alignment.Center) { Icon(Icons.Filled.Close, ft("delete"), Modifier.size(15.dp), tint = Color.White) }
                            }
                        }
                        if (photos.size < 4) IconButton({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Icon(Icons.Outlined.Image, ft("addPhoto"), Modifier.size(30.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (bad.isNotEmpty()) Text(ft("notAllowed", bad.joinToString(" ")) + "\n" + ft("rule"), Modifier.padding(top = 8.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error)
                    error?.let { Text(it, Modifier.padding(top = 8.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().imePadding().padding(16.dp), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier.clip(CircleShape).background(if (canPost) ink else ink.copy(alpha = 0.1f))
                    .clickable(enabled = canPost) {
                        busy = true; error = null
                        scope.launch {
                            try {
                                val ids = photos.map { store.uploadImage(it.jpeg, it.width, it.height).id }
                                store.publish(context, text.trim(), parentId = parent?.id, imageIds = ids, more = more.map { it.trim() })
                                nav.back()
                            } catch (e: Exception) { error = FeedText.message(context, e) }
                            busy = false
                        }
                    }.padding(horizontal = 26.dp, vertical = 12.dp),
            ) { Text(ft("post"), style = feedStyle(MaterialTheme.typography.titleSmall).copy(fontWeight = FontWeight.SemiBold), color = if (canPost) MaterialTheme.colorScheme.background else ink.copy(alpha = 0.4f)) }
        }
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
    )
}

/** The reply bar at the bottom of a post page. */
@Composable
fun FeedReplyBar(post: FeedPost, store: FeedStore, onExpand: (String) -> Unit = {}, onPosted: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val bad = FeedScript.disallowed(text)
    Column {
        if (bad.isNotEmpty()) Text(ft("notAllowed", bad.joinToString(" ")), Modifier.padding(horizontal = 16.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error)
        val me = FeedSession.user
        val ink = MaterialTheme.colorScheme.onSurface
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).clip(CircleShape).background(ink.copy(alpha = 0.08f)).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (me != null) FeedAvatar(me.id, 40.dp, me.avatarText, me.avatarVersion, me.avatarColor)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) Text(ft("replyBar", post.authorName), style = feedStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), maxLines = 1)
                androidx.compose.foundation.text.BasicTextField(
                    text, { text = it.take(FeedConfig.maxPostLength) }, Modifier.fillMaxWidth(), maxLines = 4,
                    textStyle = TextStyle(fontFamily = FeedFont.post, fontSize = 17.sp, color = ink), cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
                )
            }
            if (text.isNotBlank()) {
                val canSend = !busy && bad.isEmpty()
                Box(
                    Modifier.clip(CircleShape).background(if (canSend) ink else ink.copy(alpha = 0.1f)).clickable(enabled = canSend) {
                        busy = true
                        scope.launch {
                            try { store.publish(context, text.trim(), parentId = post.id); text = ""; onPosted() }
                            catch (e: Exception) { android.widget.Toast.makeText(context, FeedText.message(context, e), android.widget.Toast.LENGTH_SHORT).show() }
                            busy = false
                        }
                    }.padding(horizontal = 16.dp, vertical = 8.dp),
                ) { Text(ft("post"), style = feedStyle(MaterialTheme.typography.titleSmall), color = MaterialTheme.colorScheme.background) }
            }
            // Continue in the full composer (photos, more parts) with what was typed.
            Icon(
                Icons.Filled.OpenInFull, "Expand", Modifier.padding(start = 6.dp).size(32.dp).clip(CircleShape).clickable { val draft = text; text = ""; onExpand(draft) }.padding(6.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
