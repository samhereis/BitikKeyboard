package com.shoktuk.shoktukkeyboard.project.feed

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ft(key: String, vararg args: Any): String = FeedText.t(androidx.compose.ui.platform.LocalContext.current, key, *args)

/** One post in a list: picture, name and age, the words (tap a Bitik word to read it), photos, and the like / reply / link row. */
@Composable
fun FeedPostRow(
    post: FeedPost,
    store: FeedStore,
    nav: FeedNav,
    showDivider: Boolean = true,
    /** The post page's main post: the text spans the full width. */
    large: Boolean = false,
    /** Part of a thread: a line joins the avatar to the post above / below. */
    lineAbove: Boolean = false,
    lineBelow: Boolean = false,
    /** "Replying to @name" above a reply (a person's Replies list). */
    showReplyingTo: Boolean = false,
    /** The Follow pill beside the author (post page only). */
    follow: (@Composable () -> Unit)? = null,
) {
    if (store.isDeleted(post.id)) return
    @Suppress("NAME_SHADOWING") val post = store.withEdit(post)
    val onOpenPost = nav.openPost; val onOpenProfile = nav.openProfile; val onMention = nav.openMention; val onNeedsSignIn = nav.needSignIn
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var menu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var confirm by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val mine = FeedSession.user?.id == post.userId
    val context = LocalContext.current
    val liked = store.isLiked(post)
    val likes = store.likeCount(post)
    val threadLine = MaterialTheme.colorScheme.outlineVariant
    val inThread = lineAbove || lineBelow
    val showMore = !large && !inThread && post.threadCount > 0 && nav.opensPost
    val below = lineBelow || showMore
    val menuBox: @Composable () -> Unit = {
            Box {
                IconButton({ menu = true }, Modifier.size(32.dp)) { Icon(Icons.Filled.MoreHoriz, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (menu) FeedMenuSheet(listOf(
                    buildList {
                        if (mine && post.canStillEdit) add(FeedMenuItem(ft("edit"), Icons.Outlined.Edit) { nav.edit(post) })
                        add(FeedMenuItem(ft("copyLink"), Icons.Outlined.Link) {
                            (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("link", "${FeedConfig.apiBaseUrl}/p/${post.id}"))
                            Toast.makeText(context, FeedText.t(context, "linkCopied"), Toast.LENGTH_SHORT).show()
                        })
                        if (post.text.isNotEmpty()) add(FeedMenuItem(ft("copyText"), Icons.Outlined.ContentCopy) {
                            (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("text", post.text))
                            Toast.makeText(context, FeedText.t(context, "textCopied"), Toast.LENGTH_SHORT).show()
                        })
                    },
                    if (mine) listOf(FeedMenuItem(ft("delete"), Icons.Outlined.DeleteOutline, true) { confirm = "delete" })
                    else listOf(
                        FeedMenuItem(ft("report"), Icons.Outlined.ReportProblem, true) { if (FeedSession.isSignedIn) nav.report(post, post.userId) else onNeedsSignIn() },
                        FeedMenuItem(ft("block"), Icons.Outlined.Block, true) { if (FeedSession.isSignedIn) confirm = "block" else onNeedsSignIn() },
                    ),
                )) { menu = false }
            }
    }
    val nameBlock: @Composable () -> Unit = {
        Text(post.authorName, style = feedStyle(MaterialTheme.typography.titleSmall).copy(fontSize = 15.sp), maxLines = 1, modifier = Modifier.clickable { onOpenProfile(post.userId) })
        FeedPostAge(post.createdAt)
        if (post.editedAt != null) Text("  " + ft("edited"), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
    val bodyBlock: @Composable () -> Unit = {
        if (showReplyingTo && post.parentAuthorName != null) {
            Text(ft("replyingTo", post.parentAuthorName), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
        if (post.text.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            FeedWordText(post.text, size = 15.sp, profile = post.scriptProfile, onMention = onMention)
        }
        FeedImages(post)
        post.video?.let { FeedVideoView(it) }
        // A reply by someone else goes with its post, not on its own clock: only posts and the parts of a thread show one.
        FeedActionBar(post, store, nav, liked, likes, showTimeLeft = post.parentId == null || inThread)
    }
    if (large && !inThread) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.clickable { onOpenProfile(post.userId) }, verticalAlignment = Alignment.CenterVertically) {
                        FeedAvatar(post.userId, 36.dp, post.avatarText, post.avatarVersion, post.avatarColor)
                        Spacer(Modifier.width(12.dp))
                    }
                    nameBlock()
                }
                follow?.invoke()
                menuBox()
            }
            bodyBlock()
        }
    } else {
        Row(
            Modifier.fillMaxWidth().clickable { onOpenPost(post) }
                .drawBehind {
                    val x = 29.dp.toPx(); val w = 2.dp.toPx()
                    if (lineAbove) drawRoundRect(threadLine, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Size(w, 10.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(w / 2))
                    if (below) { val top = (if (lineAbove) 14.dp else 8.dp).toPx() + 4.dp.toPx() + 36.dp.toPx() + 4.dp.toPx(); drawRoundRect(threadLine, androidx.compose.ui.geometry.Offset(x, top), androidx.compose.ui.geometry.Size(w, size.height - top), androidx.compose.ui.geometry.CornerRadius(w / 2)) }
                }
                .padding(start = 12.dp, end = 4.dp, top = if (lineAbove) 14.dp else 8.dp, bottom = if (below) 4.dp else 4.dp),
        ) {
            Box(Modifier.padding(top = 4.dp).clickable { onOpenProfile(post.userId) }) { FeedAvatar(post.userId, 36.dp, post.avatarText, post.avatarVersion, post.avatarColor) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) { nameBlock(); Spacer(Modifier.weight(1f)); menuBox() }
                bodyBlock()
            }
        }
        if (showMore) Row(Modifier.fillMaxWidth().padding(start = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(36.dp), Alignment.Center) { FeedAvatar(post.userId, 20.dp, post.avatarText, post.avatarVersion, post.avatarColor) }
            Spacer(Modifier.width(12.dp))
            Text(ft("threadMore", post.threadCount), style = feedStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (confirm != null) androidx.compose.material3.AlertDialog(
        onDismissRequest = { confirm = null },
        title = { Text(ft(if (confirm == "delete") "delete" else "block"), style = feedStyle(MaterialTheme.typography.titleMedium)) },
        text = if (confirm == "block") ({ Text(ft("blockBody"), style = feedStyle()) }) else null,
        confirmButton = {
            androidx.compose.material3.TextButton({
                val action = confirm; confirm = null
                scope.launch { if (action == "delete") store.delete(post) else store.block(post.userId) }
            }) { Text(ft(if (confirm == "delete") "delete" else "block"), style = feedStyle(), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { androidx.compose.material3.TextButton({ confirm = null }) { Text(ft("cancel"), style = feedStyle()) } },
    )
    if (showDivider) HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

@Composable
private fun FeedActionBar(post: FeedPost, store: FeedStore, nav: FeedNav, liked: Boolean, likes: Int, showTimeLeft: Boolean) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
        val grey = MaterialTheme.colorScheme.onSurfaceVariant
        Row(Modifier.clickable { store.toggleLike(post, nav.needSignIn) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, ft("like"), Modifier.size(20.dp), tint = if (liked) Color(0xFFE0245E) else grey)
            if (likes > 0) Text("  $likes", style = feedStyle(MaterialTheme.typography.bodySmall), color = grey)
        }
        Row(Modifier.clickable { nav.reply(post) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ChatBubbleOutline, ft("reply"), Modifier.size(20.dp), tint = grey)
            if (post.replyCount > 0) Text("  ${post.replyCount}", style = feedStyle(MaterialTheme.typography.bodySmall), color = grey)
        }
        Icon(Icons.Outlined.Link, ft("copyLink"), Modifier.clickable {
            val link = "${FeedConfig.apiBaseUrl}/p/${post.id}"
            (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("link", link))
            Toast.makeText(context, FeedText.t(context, "linkCopied"), Toast.LENGTH_SHORT).show()
        }.padding(vertical = 8.dp).size(20.dp), tint = grey)
        if (showTimeLeft) {
            Spacer(Modifier.weight(1f))
            FeedTimeLeft(post.expiresAt)
        }
    }
}

/** How long ago a post was written, right of the author's name like Threads: now, 5m, 2h, 1d. */
@Composable
fun FeedPostAge(createdAt: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(createdAt) {
        while (true) { delay(30_000L); now = System.currentTimeMillis() }
    }
    val s = ((now - createdAt) / 1000).coerceAtLeast(0)
    val text = when {
        s >= 86_400 -> ft("timeLeftDays", (s / 86_400).toInt())
        s >= 3_600 -> ft("timeLeftHours", (s / 3_600).toInt())
        s >= 60 -> ft("timeLeftMinutes", (s / 60).toInt())
        else -> ft("timeAgoNow")
    }
    Text("  $text", style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
}

/**
 * How long a post has left before it deletes itself: 3d, 2d, 1d, then hours, minutes and (under a minute) seconds.
 * Counts down live; a tiny hourglass tells it apart from the like / reply counts beside it. Days round up (a post just made says 3d), the rest round down.
 */
@Composable
fun FeedTimeLeft(expiresAt: Long) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Ticks once a second in the last minute, every 15 seconds in the last hour, every minute before that.
    LaunchedEffect(expiresAt) {
        while (true) {
            now = System.currentTimeMillis()
            val left = expiresAt - now
            if (left <= 0) break
            delay(if (left < 60_000) 1_000L else if (left < 3_600_000) 15_000L else 60_000L)
        }
    }
    val s = kotlin.math.ceil((expiresAt - now) / 1000.0).toLong().coerceAtLeast(0)
    val text = when {
        s >= 86_400 -> ft("timeLeftDays", ((s + 86_399) / 86_400).toInt())
        s >= 3_600 -> ft("timeLeftHours", (s / 3_600).toInt())
        s >= 60 -> ft("timeLeftMinutes", (s / 60).toInt())
        else -> ft("timeLeftSeconds", s.toInt())
    }
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.padding(top = 8.dp, bottom = 8.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.HourglassBottom, null, Modifier.size(13.dp), tint = grey)
        Text(" $text", style = feedStyle(MaterialTheme.typography.bodySmall), color = grey, maxLines = 1)
    }
}

/** Threads' small Follow button: outlined while you don't follow, grey once you do. */
@Composable
fun FeedFollowPill(following: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(32.dp).clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        Alignment.Center,
    ) {
        Text(ft(if (following) "following" else "follow"), style = feedStyle(MaterialTheme.typography.labelLarge), color = if (following) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
    }
}

/** The photos of a post, side by side and scrolling when there are several. */
@Composable
private fun FeedImages(post: FeedPost) {
    val images = post.images.orEmpty()
    if (images.isEmpty()) return
    LazyRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(images) { image ->
            val ratio = if (image.h > 0) (image.w.toFloat() / image.h).coerceIn(0.6f, 1.8f) else 1f
            val height = if (images.size == 1) 240.dp else 180.dp
            val pixels = with(androidx.compose.ui.platform.LocalDensity.current) { height.roundToPx() }
            val bitmap = rememberRemoteBitmap(FeedApi.imageUrl(image.id), (pixels * ratio).toInt(), pixels)
            val modifier = Modifier.height(height).aspectRatio(ratio).clip(RoundedCornerShape(12.dp))
            if (bitmap != null) Image(bitmap.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop)
            else androidx.compose.foundation.layout.Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
        }
    }
}
