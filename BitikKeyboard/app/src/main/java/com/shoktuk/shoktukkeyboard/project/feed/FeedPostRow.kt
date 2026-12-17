package com.shoktuk.shoktukkeyboard.project.feed

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
) {
    if (store.isDeleted(post.id)) return
    val onOpenPost = nav.openPost; val onOpenProfile = nav.openProfile; val onMention = nav.openMention; val onNeedsSignIn = nav.needSignIn
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var menu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var confirm by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val mine = FeedSession.user?.id == post.userId
    val context = LocalContext.current
    val liked = store.isLiked(post)
    val likes = store.likeCount(post)
    Row(Modifier.fillMaxWidth().clickable { onOpenPost(post) }.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp)) {
        Box(Modifier.padding(top = 4.dp).clickable { onOpenProfile(post.userId) }) { FeedAvatar(post.userId, 36.dp, post.avatarText, post.avatarVersion, post.avatarColor) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(post.authorName, style = feedStyle(MaterialTheme.typography.titleSmall).copy(fontSize = 15.sp), maxLines = 1, modifier = Modifier.clickable { onOpenProfile(post.userId) })
            if (post.editedAt != null) Text("  " + ft("edited"), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Box {
                IconButton({ menu = true }, Modifier.size(32.dp)) { Icon(Icons.Filled.MoreHoriz, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text(ft("copyText"), style = feedStyle()) }, onClick = {
                        menu = false
                        (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("text", post.text))
                        Toast.makeText(context, FeedText.t(context, "textCopied"), Toast.LENGTH_SHORT).show()
                    })
                    if (mine) {
                        if (post.canStillEdit) DropdownMenuItem(text = { Text(ft("edit"), style = feedStyle()) }, onClick = { menu = false; nav.edit(post) })
                        DropdownMenuItem(text = { Text(ft("delete"), style = feedStyle(), color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; confirm = "delete" })
                    } else {
                        DropdownMenuItem(text = { Text(ft("report"), style = feedStyle()) }, onClick = { menu = false; if (FeedSession.isSignedIn) nav.report(post, post.userId) else onNeedsSignIn() })
                        DropdownMenuItem(text = { Text(ft("block"), style = feedStyle(), color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; if (FeedSession.isSignedIn) confirm = "block" else onNeedsSignIn() })
                    }
                }
            }
        }
        if (post.parentAuthorName != null) {
            Text(ft("replyingTo", post.parentAuthorName), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
        if (post.text.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            FeedWordText(post.text, size = 15.sp, profile = post.scriptProfile, onMention = onMention)
        }
        FeedImages(post)
        Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
            val grey = MaterialTheme.colorScheme.onSurfaceVariant
            Row(Modifier.clickable { store.toggleLike(post, onNeedsSignIn) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, ft("like"), Modifier.size(20.dp), tint = if (liked) Color(0xFFE0245E) else grey)
                if (likes > 0) Text("  $likes", style = feedStyle(MaterialTheme.typography.bodySmall), color = grey)
            }
            Row(Modifier.clickable { onOpenPost(post) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ChatBubbleOutline, ft("reply"), Modifier.size(20.dp), tint = grey)
                if (post.replyCount > 0) Text("  ${post.replyCount}", style = feedStyle(MaterialTheme.typography.bodySmall), color = grey)
            }
            Icon(Icons.Outlined.Link, ft("copyLink"), Modifier.clickable {
                val link = "${FeedConfig.apiBaseUrl}/p/${post.id}"
                (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("link", link))
                Toast.makeText(context, FeedText.t(context, "linkCopied"), Toast.LENGTH_SHORT).show()
            }.padding(vertical = 8.dp).size(20.dp), tint = grey)
        }
        }
    }
    if (confirm != null) androidx.compose.material3.AlertDialog(
        onDismissRequest = { confirm = null },
        title = { Text(ft(if (confirm == "delete") "delete" else "block"), style = feedStyle(MaterialTheme.typography.titleMedium)) },
        text = { if (confirm == "block") Text(ft("blockBody"), style = feedStyle()) },
        confirmButton = {
            androidx.compose.material3.TextButton({
                val action = confirm; confirm = null
                scope.launch { if (action == "delete") store.delete(post) else store.block(post.userId) }
            }) { Text(ft(if (confirm == "delete") "delete" else "block"), style = feedStyle(), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { androidx.compose.material3.TextButton({ confirm = null }) { Text(ft("cancel"), style = feedStyle()) } },
    )
    if (showDivider) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

/** The photos of a post, side by side and scrolling when there are several. */
@Composable
private fun FeedImages(post: FeedPost) {
    val images = post.images.orEmpty()
    if (images.isEmpty()) return
    LazyRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(images) { image ->
            val bitmap = rememberRemoteBitmap(FeedApi.imageUrl(image.id))
            val ratio = if (image.h > 0) (image.w.toFloat() / image.h).coerceIn(0.6f, 1.8f) else 1f
            val modifier = Modifier.height(if (images.size == 1) 240.dp else 180.dp).aspectRatio(ratio).clip(RoundedCornerShape(12.dp))
            if (bitmap != null) Image(bitmap.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop)
            else androidx.compose.foundation.layout.Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
        }
    }
}
