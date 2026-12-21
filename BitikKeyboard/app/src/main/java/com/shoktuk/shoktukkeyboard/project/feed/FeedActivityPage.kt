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
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.outlined.ChatBubbleOutline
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

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.foundation.verticalScroll
/** Likes, replies, follows and @mentions of you in the last 3 days, newest first. In sections (new, today, yesterday, earlier); several likes of one post or several new followers become one line "@a and 3 more", like iOS and Threads. */
@Composable
fun FeedActivityPage(store: FeedStore, nav: FeedNav) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var items by remember { mutableStateOf<List<FeedActivityItem>?>(null) }
    var filter by remember { mutableStateOf("all") }
    /** What was already seen when the tab opened: lines newer than this are "New". */
    val seenBefore = remember { store.activitySeenUpTo }
    val followedHere = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    LaunchedEffect(FeedSession.token) { items = store.activity() ?: emptyList() }
    LaunchedEffect(items) { items?.maxOfOrNull { it.at }?.let { store.markActivitySeen(context, it) } }
    val ink = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxSize()) {
        Text(ft("tabActivity"), Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), style = feedStyle(MaterialTheme.typography.headlineMedium).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
        if (!items.isNullOrEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all" to "activityAll", "reply" to "tabReplies", "follow" to "activityFollows", "mention" to "activityMentions").forEach { (code, key) ->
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
        val shown = items?.filter { filter == "all" || it.kind == filter }?.sortedByDescending { it.at }
        FeedPullRefresh({ items = store.activity() ?: items }) {
            when {
                shown == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                shown.isEmpty() -> Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Top) {
                    Spacer(Modifier.height(72.dp))
                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.FavoriteBorder, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Spacer(Modifier.height(12.dp))
                    Text(ft("noActivity"), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
                else -> {
                    val zone = java.util.Calendar.getInstance()
                    fun dayOf(at: Long): Int { zone.timeInMillis = at; return zone.get(java.util.Calendar.YEAR) * 400 + zone.get(java.util.Calendar.DAY_OF_YEAR) }
                    val today = dayOf(System.currentTimeMillis())
                    val yesterday = dayOf(System.currentTimeMillis() - 86_400_000L)
                    fun section(item: FeedActivityItem) = when {
                        item.at > seenBefore -> 0
                        dayOf(item.at) == today -> 1
                        dayOf(item.at) == yesterday -> 2
                        else -> 3
                    }
                    val titles = listOf("activityNew", "activityToday", "activityYesterday", "activityEarlier")
                    val groups = (0..3).mapNotNull { index ->
                        val lines = mutableListOf<MutableList<FeedActivityItem>>()
                        val heads = mutableMapOf<String, Int>()
                        shown.filter { section(it) == index }.forEach { item ->
                            val key = when (item.kind) { "like" -> "like-" + (item.postId ?: ""); "follow" -> "follow"; else -> null }
                            val at = key?.let { heads[it] }
                            if (at != null) lines[at].add(item) else { if (key != null) heads[key] = lines.size; lines.add(mutableListOf(item)) }
                        }
                        if (lines.isEmpty()) null else titles[index] to lines.map { it.toList() }
                    }
                    LazyColumn(Modifier.fillMaxSize()) {
                        groups.forEach { (titleKey, lines) ->
                            item(key = "h-$titleKey") { Text(ft(titleKey), Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp), style = feedStyle(MaterialTheme.typography.titleMedium).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) }
                            items(lines, key = { line -> "${titleKey}-${line[0].kind}-${line[0].actorId}-${line[0].at}-${line[0].postId}" }) { line ->
                                ActivityLine(line, store, nav, followedHere) { item, follow -> scope.launch { store.setFollowing(follow, item.actorId)?.let { followedHere[item.actorId] = it.followedByMe } } }
                                HorizontalDivider(Modifier.padding(start = 76.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityLine(line: List<FeedActivityItem>, store: FeedStore, nav: FeedNav, followedHere: Map<String, Boolean>, onFollow: (FeedActivityItem, Boolean) -> Unit) {
    val context = LocalContext.current
    val item = line[0]
    val others = line.size - 1
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    val (icon, badgeColor) = when (item.kind) {
        "like" -> androidx.compose.material.icons.Icons.Filled.Favorite to androidx.compose.ui.graphics.Color(0xFFFF4073)
        "reply" -> androidx.compose.material.icons.Icons.Filled.ChatBubble to androidx.compose.ui.graphics.Color(0xFF2F80ED)
        "follow" -> androidx.compose.material.icons.Icons.Filled.PersonAdd to androidx.compose.ui.graphics.Color(0xFF9B51E0)
        else -> androidx.compose.material.icons.Icons.Filled.AlternateEmail to androidx.compose.ui.graphics.Color(0xFF27AE60)
    }
    val open = { if (item.kind == "follow" || item.postId == null) nav.openProfile(item.actorId) else nav.push(FeedPage.Post(item.postId, null)) }
    Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp), verticalAlignment = Alignment.Top) {
        // The picture opens the person's page; the rest of the row opens what it is about (the post).
        Box(Modifier.padding(end = 6.dp).clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { nav.openProfile(item.actorId) }) {
            FeedAvatar(item.actorId, 44.dp, item.actorAvatarText, item.actorAvatarVersion, item.actorAvatarColor)
            Box(
                Modifier.align(Alignment.BottomEnd).offset(6.dp, 6.dp).size(22.dp).clip(androidx.compose.foundation.shape.CircleShape).background(badgeColor)
                    .border(2.dp, MaterialTheme.colorScheme.background, androidx.compose.foundation.shape.CircleShape),
                Alignment.Center,
            ) { androidx.compose.material3.Icon(icon, null, Modifier.size(12.dp), tint = androidx.compose.ui.graphics.Color.White) }
        }
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f).clickable { open() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("@" + item.actorName, style = feedStyle().copy(fontFamily = FeedFont.post, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 16.sp), maxLines = 1, modifier = Modifier.weight(1f, fill = false).clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { nav.openProfile(item.actorId) })
                if (others > 0) Text(" " + ft("activityAndOthers", others), style = feedStyle().copy(fontFamily = FeedFont.post, fontSize = 16.sp), maxLines = 1)
                Text("  " + feedTimeAgo(context, item.at), style = feedStyle(MaterialTheme.typography.bodyMedium), color = grey, maxLines = 1)
            }
            when (item.kind) {
                "like" -> if (item.excerpt.isNotEmpty()) Text(item.excerpt, style = feedStyle().copy(fontFamily = FeedFont.post), color = grey, maxLines = 2, overflow = TextOverflow.Ellipsis)
                "follow" -> if (others == 0) Text(ft("activityFollowed"), style = feedStyle(), color = grey)
                "reply" -> {
                    if (!item.context.isNullOrEmpty()) Text(item.context, style = feedStyle().copy(fontFamily = FeedFont.post), color = grey, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(item.excerpt, style = feedStyle().copy(fontFamily = FeedFont.post), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    ActivityActions(item, store, nav)
                }
                else -> {
                    Text(ft("activityMentioned"), style = feedStyle(), color = grey)
                    Text(item.excerpt, style = feedStyle().copy(fontFamily = FeedFont.post), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    ActivityActions(item, store, nav)
                }
            }
        }
        if (item.kind == "follow" && others == 0) {
            val following = followedHere[item.actorId] ?: item.followedByMe ?: false
            FeedFollowPill(following) { onFollow(item, !following) }
        }
    }
}

/** The heart and the reply count under a reply or a mention, as Threads has them. */
@Composable
private fun ActivityActions(item: FeedActivityItem, store: FeedStore, nav: FeedNav) {
    val id = item.itemId ?: return
    val state = store.likeState(id, item.likedByMe ?: false, item.likeCount ?: 0)
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.clickable { store.toggleLike(id, item.likedByMe ?: false, item.likeCount ?: 0) { nav.needSignIn() } }, verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(if (state.liked) androidx.compose.material.icons.Icons.Filled.Favorite else androidx.compose.material.icons.Icons.Outlined.FavoriteBorder, null, Modifier.size(20.dp), tint = if (state.liked) androidx.compose.ui.graphics.Color(0xFFFF4073) else grey)
            if (state.count > 0) Text("  ${state.count}", style = feedStyle(MaterialTheme.typography.bodySmall), color = grey)
        }
        Row(Modifier.clickable { if (item.postId != null) nav.push(FeedPage.Post(item.postId, null)) }, verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.ChatBubbleOutline, null, Modifier.size(20.dp), tint = grey)
            val n = item.replyCount ?: 0
            if (n > 0) Text("  $n", style = feedStyle(MaterialTheme.typography.bodySmall), color = grey)
        }
    }
}
