package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Likes, replies, follows and @mentions of you in the last 3 days, newest first. */
@Composable
fun FeedActivityPage(store: FeedStore, nav: FeedNav) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<FeedActivityItem>?>(null) }
    var filter by remember { mutableStateOf("all") }
    LaunchedEffect(FeedSession.token) { items = store.activity() ?: emptyList() }
    LaunchedEffect(items) { items?.maxOfOrNull { it.at }?.let { store.markActivitySeen(context, it) } }
    Column(Modifier.fillMaxSize()) {
        Text(ft("tabActivity"), Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), style = feedStyle(MaterialTheme.typography.headlineMedium).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
        if (!items.isNullOrEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val ink = MaterialTheme.colorScheme.onSurface
            listOf("all" to "activityAll", "like" to "activityLikes", "follow" to "activityFollows", "mention" to "activityMentions").forEach { (code, key) ->
                val on = filter == code
                Text(
                    ft(key),
                    Modifier.clip(androidx.compose.foundation.shape.CircleShape).background(if (on) ink else androidx.compose.ui.graphics.Color.Transparent)
                        .border(if (on) 0.dp else 1.dp, MaterialTheme.colorScheme.outlineVariant, androidx.compose.foundation.shape.CircleShape)
                        .clickable { filter = code }.padding(horizontal = 16.dp, vertical = 7.dp),
                    style = feedStyle(MaterialTheme.typography.titleSmall), color = if (on) MaterialTheme.colorScheme.background else ink,
                )
            }
        }
        val shown = items?.filter { filter == "all" || it.kind == filter || (filter == "mention" && it.kind == "reply") }
        when {
            shown == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            shown.isEmpty() -> Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Top) {
                Spacer(Modifier.height(72.dp))
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.FavoriteBorder, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                Spacer(Modifier.height(12.dp))
                Text(ft("noActivity"), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(shown, key = { "${it.kind}-${it.actorId}-${it.at}-${it.postId}" }) { item ->
                    val verb = ft(when (item.kind) { "like" -> "activityLiked"; "reply" -> "activityReplied"; "follow" -> "activityFollowed"; else -> "activityMentioned" })
                    Row(Modifier.fillMaxWidth().clickable {
                        if (item.kind == "follow" || item.postId == null) nav.openProfile(item.actorId) else nav.push(FeedPage.Post(item.postId, null))
                    }.padding(16.dp, 10.dp), verticalAlignment = Alignment.Top) {
                        FeedAvatar(item.actorId, 40.dp, item.actorAvatarText, item.actorAvatarVersion, item.actorAvatarColor)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row { Text(item.actorName, style = feedStyle(MaterialTheme.typography.titleSmall)); Text("  " + feedTimeAgo(context, item.at), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Text(verb, style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (item.excerpt.isNotEmpty()) Text(item.excerpt, style = feedStyle().copy(fontFamily = FeedFont.post), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}
