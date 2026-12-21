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
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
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

/** The photo button's picture, drawn like Threads' own: a soft rounded square with a wavy hill and a small sun, round line ends. */
val FeedPhotoIcon: ImageVector by lazy {
    ImageVector.Builder("FeedPhoto", 24.dp, 24.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(8.5f, 3.5f); horizontalLineTo(15.5f)
            arcTo(5f, 5f, 0f, false, true, 20.5f, 8.5f); verticalLineTo(15.5f)
            arcTo(5f, 5f, 0f, false, true, 15.5f, 20.5f); horizontalLineTo(8.5f)
            arcTo(5f, 5f, 0f, false, true, 3.5f, 15.5f); verticalLineTo(8.5f)
            arcTo(5f, 5f, 0f, false, true, 8.5f, 3.5f); close()
            moveTo(9.9f, 9f); arcTo(1.4f, 1.4f, 0f, true, true, 7.1f, 9f); arcTo(1.4f, 1.4f, 0f, true, true, 9.9f, 9f); close()
            moveTo(3.8f, 15.2f); curveTo(6.5f, 11.2f, 9.5f, 11.2f, 12f, 14.2f); curveTo(14.2f, 16.8f, 17.4f, 16.2f, 20.2f, 12.2f)
        }
    }.build()
}

/** What one part of the bitme carries: its own photos or one video (not both). A video takes a moment to shrink, so it shows a spinner meanwhile. */
class FeedPartMedia {
    val photos = mutableStateListOf<FeedPreparedPhoto>()
    var video by mutableStateOf<FeedPreparedVideo?>(null)
    var preparing by mutableStateOf(false)
    val hasMedia get() = photos.isNotEmpty() || video != null
}

/** Writing a new bitme: the words, more parts for a thread, and up to four photos. */
@Composable
fun FeedComposePage(store: FeedStore, nav: FeedNav, page: FeedPage.Compose = FeedPage.Compose()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val parent = page.parent
    // The parts of the bitme: the first is the post, the rest continue it as a thread.
    val parts = remember { mutableStateListOf(page.draft) }
    // What each part carries (same order as `parts`).
    val media = remember { mutableStateListOf(FeedPartMedia()) }
    var pickTarget by remember { mutableStateOf<FeedPartMedia?>(null) }
    // Where a send that stopped halfway (a later part failed) goes on from.
    var rootId by remember { mutableStateOf<String?>(null) }
    var postedMore by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
        val target = pickTarget ?: return@rememberLauncherForActivityResult
        scope.launch {
            val movie = uris.firstOrNull { context.contentResolver.getType(it)?.startsWith("video/") == true }
            if (movie != null) {
                if (target.video == null && target.photos.isEmpty() && !target.preparing) {
                    target.preparing = true; error = null
                    val prepared = FeedVideoTools.prepare(context, movie)
                    if (prepared != null) target.video = prepared else error = FeedText.message(context, FeedApiError.Rejected("bad_video"))
                    target.preparing = false
                }
            } else if (target.video == null) {
                uris.forEach { if (target.photos.size < 4) FeedImageTools.prepare(context, it)?.let(target.photos::add) }
            }
        }
    }
    val limit = FeedConfig.maxPostLength
    val canThread = parent == null // only a new bitme grows into a thread; a reply is one part
    var focusTarget by remember { mutableStateOf(0) }
    var focusTick by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf(0) }
    fun focusPart(i: Int) { focusTarget = i; focusTick++ }
    /** Typing past the limit moves the extra words into the next part (at a space when one is near), like Threads. */
    fun setPart(i: Int, value: String) {
        if (value.length <= limit) { parts[i] = value; return }
        if (!canThread || parts.size >= FeedConfig.maxThreadParts) { parts[i] = value.take(limit); return }
        var head = value.take(limit)
        var tail = value.drop(limit)
        if (tail.first().isWhitespace()) tail = tail.drop(1)
        else {
            val space = head.indexOfLast { it.isWhitespace() }
            if (space >= 0 && head.length - space <= 60) { tail = head.substring(space + 1) + tail; head = head.substring(0, space) }
        }
        parts[i] = head
        parts.add(i + 1, "")
        media.add(i + 1, FeedPartMedia())
        focusPart(i + 1)
        setPart(i + 1, tail)
    }
    val bad = parts.flatMap { FeedScript.disallowed(it) }.distinct()
    /** The parts that have something to send: words, photos or a video. */
    val sendable = parts.indices.filter { parts[it].isNotBlank() || media[it].hasMedia }
    val canPost = !busy && bad.isEmpty() && sendable.isNotEmpty() && media.none { it.preparing } && parts.all { it.trim().length <= limit }
    val activeLength = parts[active.coerceIn(0, parts.size - 1)].trim().length

    val me = FeedSession.user
    val ink = MaterialTheme.colorScheme.onSurface
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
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
            Spacer(Modifier.height(8.dp))
            // One row per part: the avatar with the thread line under it, and the words.
            parts.forEachIndexed { index, part ->
                val hasNext = canThread && (index < parts.size - 1 || parts.size < FeedConfig.maxThreadParts)
                Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
                    Column(Modifier.width(44.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (me != null) FeedAvatar(me.id, 44.dp, me.avatarText, me.avatarVersion, me.avatarColor) else Spacer(Modifier.size(44.dp))
                        if (hasNext) Box(Modifier.padding(top = 4.dp, bottom = 4.dp).width(2.dp).weight(1f).background(ink.copy(alpha = 0.15f)))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).padding(bottom = if (hasNext) 6.dp else 0.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(me?.username ?: "", style = feedStyle(MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.SemiBold))
                            // Like Threads: which part of the thread this is, once there is more than one.
                            if (parts.size > 1) Text(
                                "${index + 1} / ${parts.size}", Modifier.padding(start = 8.dp).clip(CircleShape).background(ink.copy(alpha = 0.08f)).padding(horizontal = 8.dp, vertical = 2.dp),
                                fontSize = 12.sp, color = quiet,
                            )
                            Spacer(Modifier.weight(1f))
                            if (index > 0) Icon(
                                Icons.Filled.Close, ft("delete"),
                                Modifier.size(28.dp).clip(CircleShape).clickable { parts.removeAt(index); media.removeAt(index); focusPart(maxOf(0, index - 1)) }.padding(6.dp), tint = quiet,
                            )
                        }
                        FeedLetterWarning(part)
                        PartField(
                            part, { setPart(index, it) },
                            if (parent != null) (if (index == 0) ft("replyToPlaceholder", parent.authorName) else ft("addAnotherReply")) else ft(if (index == 0) "placeholder" else "addToThread"),
                            focusTarget == index, focusTick, { active = index },
                        )
                        run {
                            val m = media[index]
                            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                m.photos.forEachIndexed { i, p ->
                                    Box {
                                        Image(p.preview.asImageBitmap(), null, Modifier.size(84.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                                        Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(24.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).clickable { m.photos.removeAt(i) }, contentAlignment = Alignment.Center) { Icon(Icons.Filled.Close, ft("delete"), Modifier.size(15.dp), tint = Color.White) }
                                    }
                                }
                                m.video?.let { v ->
                                    Box {
                                        Image(v.preview.asImageBitmap(), null, Modifier.size(84.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                                        Box(Modifier.align(Alignment.Center).size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(22.dp), tint = Color.White)
                                        }
                                        Text(FeedVideoTools.clock(v.milliseconds), Modifier.align(Alignment.BottomStart).padding(4.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 2.dp), color = Color.White, fontSize = 11.sp)
                                        Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(24.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).clickable { m.video = null }, contentAlignment = Alignment.Center) { Icon(Icons.Filled.Close, ft("delete"), Modifier.size(15.dp), tint = Color.White) }
                                    }
                                }
                                if (m.preparing) Box(Modifier.size(84.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
                            }
                            if (m.photos.size < 4 && m.video == null && !m.preparing) Icon(
                                FeedPhotoIcon, ft("addPhoto"),
                                // Its drawn edge starts where the text starts (36 dp touch area minus the 6 dp padding and the 2.6 dp the square sits inside its picture).
                                Modifier.padding(top = 4.dp, bottom = 6.dp).offset(x = (-8.6).dp).size(36.dp).clip(CircleShape).clickable { pickTarget = m; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }.padding(6.dp),
                                tint = quiet,
                            )
                        }
                    }
                }
            }
            // The next part is always offered, like Threads: a small faded avatar and "Add to thread".
            if (canThread && parts.size < FeedConfig.maxThreadParts) Row(
                Modifier.fillMaxWidth().clickable {
                    if (parts.last().isNotBlank() || media.last().hasMedia) { parts.add(""); media.add(FeedPartMedia()) }
                    focusPart(parts.size - 1)
                }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(44.dp), contentAlignment = Alignment.Center) {
                    if (me != null) Box(Modifier.alpha(0.5f)) { FeedAvatar(me.id, 20.dp, me.avatarText, me.avatarVersion, me.avatarColor) }
                }
                Spacer(Modifier.width(12.dp))
                Text(ft("addToThread"), style = feedStyle(), color = quiet)
            }
            error?.let { Text(it, Modifier.padding(top = 8.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error) }
            // Below everything: why bitmes disappear (they are deleted after 3 days).
            // In Bitik (or Arabic) the note reads right to left, like a post: the direction flips so it sits at the right edge.
            val notice = ft("postNotice")
            CompositionLocalProvider(LocalLayoutDirection provides if (FeedScript.isRightToLeft(notice)) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Text(notice, Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 16.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = quiet, textAlign = TextAlign.Start)
            }
        }
        // Above the keyboard, like Threads: the count ring only once the limit is near, and the Post pill on the right.
        Row(Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            if (limit - activeLength <= 100) FeedCountRing(activeLength, limit)
            Box(
                Modifier.clip(CircleShape).background(if (canPost || busy) ink else ink.copy(alpha = 0.1f))
                    .clickable(enabled = canPost) {
                        busy = true; error = null
                        scope.launch {
                            try {
                                val first = sendable.first()
                                val rest = sendable.drop(1)
                                suspend fun upload(m: FeedPartMedia): Pair<List<String>, String?> =
                                    m.photos.map { store.uploadImage(it.jpeg, it.width, it.height).id } to m.video?.let { store.uploadVideo(it).id }
                                if (rest.none { media[it].hasMedia }) {
                                    // Words only after the first part: the server saves them together with it.
                                    val (ids, videoId) = upload(media[first])
                                    store.publish(context, parts[first].trim(), parentId = parent?.id, imageIds = ids, videoId = videoId, more = rest.map { parts[it].trim() }.filter { it.isNotEmpty() })
                                } else {
                                    // A later part has its own photos or video: each goes under the first one as its continuation, in order.
                                    if (rootId == null) {
                                        val (ids, videoId) = upload(media[first])
                                        rootId = store.publish(context, parts[first].trim(), imageIds = ids, videoId = videoId).id
                                    }
                                    while (postedMore < rest.size) {
                                        val i = rest[postedMore]
                                        val (ids, videoId) = upload(media[i])
                                        store.publish(context, parts[i].trim(), parentId = rootId, imageIds = ids, videoId = videoId)
                                        postedMore++
                                    }
                                    store.refresh()
                                }
                                media.forEach { it.video?.file?.delete() }
                                nav.back()
                            } catch (e: Exception) { error = FeedText.message(context, e) }
                            busy = false
                        }
                    }.padding(horizontal = 22.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (busy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.background)
                else Text(ft("post"), style = feedStyle(MaterialTheme.typography.titleSmall).copy(fontWeight = FontWeight.SemiBold), color = if (canPost) MaterialTheme.colorScheme.background else ink.copy(alpha = 0.4f))
            }
        }
    }
}

/** One part of the bitme: a text box that grows with its words, with no frame (like Threads). */
@Composable
private fun PartField(value: String, onChange: (String) -> Unit, placeholder: String, focusMe: Boolean, focusTick: Int, onFocused: () -> Unit) {
    val requester = remember { androidx.compose.ui.focus.FocusRequester() }
    var field by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(value, androidx.compose.ui.text.TextRange(value.length))) }
    if (field.text != value) field = androidx.compose.ui.text.input.TextFieldValue(value, androidx.compose.ui.text.TextRange(value.length))
    androidx.compose.runtime.LaunchedEffect(focusTick) { if (focusMe) runCatching { requester.requestFocus() } }
    val ink = MaterialTheme.colorScheme.onSurface
    // An empty box takes the direction of its placeholder (Bitik and Arabic read right to left: the placeholder and the caret sit at the right);
    // once something is typed the text decides, as in a post.
    val direction = if (value.isEmpty() && FeedScript.isRightToLeft(placeholder)) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
    Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(vertical = 4.dp)) {
        if (value.isEmpty()) Text(placeholder, style = feedStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
        androidx.compose.foundation.text.BasicTextField(
            field, { field = it; onChange(it.text) },
            Modifier.fillMaxWidth().focusRequester(requester).onFocusChanged { if (it.isFocused) onFocused() },
            textStyle = TextStyle(fontFamily = FeedFont.post, fontSize = MaterialTheme.typography.bodyLarge.fontSize, color = ink),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
            visualTransformation = FeedDisallowedTransformation(FeedRed),
        )
    }
    }
}

/** A ring that fills as the text grows (like Threads); the number of letters left shows near the end. */
@Composable
private fun FeedCountRing(count: Int, limit: Int) {
    val left = limit - count
    val orange = Color(0xFFFF9500)
    val tint = if (left < 0) MaterialTheme.colorScheme.error else if (left <= 20) orange else MaterialTheme.colorScheme.onSurface
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (left <= 100) Text("$left", fontSize = 12.sp, color = if (left < 0) MaterialTheme.colorScheme.error else if (left <= 20) orange else MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
            val w = 2.5.dp.toPx()
            val topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2)
            val box = androidx.compose.ui.geometry.Size(size.width - w, size.height - w)
            drawArc(track, 0f, 360f, false, topLeft, box, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
            drawArc(tint, -90f, 360f * minOf(count.toFloat() / limit, 1f), false, topLeft, box, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }
}

/** The reply bar at the bottom of a post page. */
@Composable
fun FeedReplyBar(post: FeedPost, store: FeedStore, startFocused: Boolean = false, focusTick: Int = 0, onExpand: (String) -> Unit = {}, onPosted: () -> Unit) {
    val context = LocalContext.current
    // Focus (and the keyboard) when the page was opened by the comment button, and again on every comment-button tap on the page.
    val requester = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    androidx.compose.runtime.LaunchedEffect(focusTick) {
        if (focusTick == 0 && !startFocused) return@LaunchedEffect
        if (focusTick == 0) kotlinx.coroutines.delay(350) // after the page has slid in
        runCatching { requester.requestFocus() }
        keyboard?.show()
    }
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val bad = FeedScript.disallowed(text)
    // Lifts with the keyboard, so the bar sits right above it. The app's bottom bar (under this page) is covered by the keyboard too,
    // so only the part of the keyboard that is above that bar is added: the distance from this page's bottom edge to the screen's is measured.
    val density = androidx.compose.ui.platform.LocalDensity.current
    var below by remember { mutableStateOf(0) }
    val lift = (WindowInsets.ime.getBottom(density) - below).coerceAtLeast(0)
    Box(Modifier.onGloballyPositioned { below = (it.findRootCoordinates().size.height - (it.positionInRoot().y + it.size.height)).toInt().coerceAtLeast(0) }) {
    Column(Modifier.padding(bottom = with(density) { lift.toDp() })) {
        Box(Modifier.padding(horizontal = 16.dp)) { FeedLetterWarning(text) }
        val me = FeedSession.user
        val ink = MaterialTheme.colorScheme.onSurface
        // As in Threads: the field is a pill (the expand button inside it) and the post button is a round arrow button beside it.
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.Bottom) {
        Row(
            Modifier.weight(1f).clip(CircleShape).background(ink.copy(alpha = 0.08f)).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (me != null) FeedAvatar(me.id, 40.dp, me.avatarText, me.avatarVersion, me.avatarColor)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) Text(ft("replyBar", post.authorName), style = feedStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), maxLines = 1)
                androidx.compose.foundation.text.BasicTextField(
                    text, { text = it.take(FeedConfig.maxPostLength) }, Modifier.fillMaxWidth().focusRequester(requester), maxLines = 4,
                    textStyle = TextStyle(fontFamily = FeedFont.post, fontSize = 17.sp, color = ink), cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
                    visualTransformation = FeedDisallowedTransformation(FeedRed),
                )
            }
            // Continue in the full composer (photos, more parts) with what was typed.
            Icon(
                Icons.Filled.OpenInFull, "Expand", Modifier.padding(start = 6.dp).size(32.dp).clip(CircleShape).clickable { val draft = text; text = ""; onExpand(draft) }.padding(6.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (text.isNotBlank()) {
            val canSend = !busy && bad.isEmpty()
            Box(
                Modifier.padding(start = 8.dp).size(56.dp).clip(CircleShape).background(if (canSend) ink else ink.copy(alpha = 0.12f)).clickable(enabled = canSend) {
                    busy = true
                    scope.launch {
                        try { store.publish(context, text.trim(), parentId = post.id); text = ""; onPosted() }
                        catch (e: Exception) { android.widget.Toast.makeText(context, FeedText.message(context, e), android.widget.Toast.LENGTH_SHORT).show() }
                        busy = false
                    }
                },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.ArrowUpward, ft("post"), Modifier.size(26.dp), tint = if (canSend) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        }
    }
    }
}


/** The red of the warning and of the letters it is about (iOS's system red). */
val FeedRed = Color(0xFFFF3B30)

/**
 * The warning above a text box once it holds a letter the Feed doesn't allow, like on iOS. It only states the rule: the letters
 * themselves are already red in the text. Nothing shows until it happens.
 */
@Composable
fun FeedLetterWarning(text: String) {
    if (FeedScript.disallowed(text).isEmpty()) return
    // A soft red card with the red icon and the rule, as on iOS.
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(12.dp)).background(FeedRed.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Filled.Error, null, Modifier.padding(top = 2.dp).size(18.dp), tint = FeedRed)
        Text(ft("rule"), Modifier.weight(1f, fill = false), style = feedStyle(MaterialTheme.typography.bodySmall).copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
