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
    onOpenPost: (FeedPost) -> Unit,
    onOpenProfile: (String) -> Unit,
    onMention: (String) -> Unit,
    onNeedsSignIn: () -> Unit,
    showDivider: Boolean = true,
) {
    val context = LocalContext.current
    val liked = store.isLiked(post)
    val likes = store.likeCount(post)
    Column(Modifier.fillMaxWidth().clickable { onOpenPost(post) }.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clickable { onOpenProfile(post.userId) }, verticalAlignment = Alignment.CenterVertically) {
                FeedAvatar(post.userId, 36.dp, post.avatarText, post.avatarVersion, post.avatarColor)
                Spacer(Modifier.width(10.dp))
                Text(post.authorName, style = feedStyle(MaterialTheme.typography.titleSmall))
            }
            Spacer(Modifier.width(8.dp))
            Text(feedTimeAgo(context, post.createdAt) + if (post.editedAt != null) " · " + ft("edited") else "", style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (post.parentAuthorName != null) {
            Text(ft("replyingTo", post.parentAuthorName), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
        if (post.text.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FeedWordText(post.text, profile = post.scriptProfile, onMention = onMention)
        }
        FeedImages(post)
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { store.toggleLike(post, onNeedsSignIn) }) {
                Icon(if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, ft("like"), tint = if (liked) Color(0xFFE0245E) else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (likes > 0) Text("$likes", style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            IconButton(onClick = { onOpenPost(post) }) { Icon(Icons.Outlined.ChatBubbleOutline, ft("reply"), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (post.replyCount > 0) Text("${post.replyCount}", style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            IconButton(onClick = {
                val link = "${FeedConfig.apiBaseUrl}/p/${post.id}"
                (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("link", link))
                Toast.makeText(context, FeedText.t(context, "linkCopied"), Toast.LENGTH_SHORT).show()
            }) { Icon(Icons.Outlined.Link, ft("copyLink"), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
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
