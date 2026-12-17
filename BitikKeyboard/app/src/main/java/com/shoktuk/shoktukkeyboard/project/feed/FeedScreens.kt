package com.shoktuk.shoktukkeyboard.project.feed

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

/** Where the Feed tab is: the three main pages, or something opened on top of them. */
sealed interface FeedPage {
    data object Home : FeedPage
    data object Search : FeedPage
    data object Settings : FeedPage
    data class Post(val id: String, val first: FeedPost?) : FeedPage
    data class Profile(val userId: String?, val username: String?) : FeedPage
}

/** The Feed (Bitme) tab. Has its own little back stack, so the app's bottom bar stays where it is. */
@Composable
fun FeedRoot(openSettings: Boolean = false, onSettingsClosed: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { FeedSettings.init(context); FeedSession.init(context) }
    val store: FeedStore = viewModel()
    var stack by remember { mutableStateOf(listOf<FeedPage>(FeedPage.Home)) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(openSettings) { if (openSettings) { stack = stack + FeedPage.Settings; onSettingsClosed() } }

    BackHandler(enabled = stack.size > 1) { stack = stack.dropLast(1) }
    val push = { page: FeedPage -> stack = stack + page }
    val current = stack.last()

    Column(Modifier.fillMaxSize()) {
        if (stack.size == 1) {
            TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(if (tab == 0) Icons.Filled.Home else Icons.Outlined.Home, ft("tabFeed")) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(if (tab == 1) Icons.Filled.Search else Icons.Outlined.Search, ft("tabSearch")) })
            }
        }
        Box(Modifier.weight(1f)) {
            val openPost = { p: FeedPost -> push(FeedPage.Post(p.id, p)) }
            val openProfile = { id: String -> push(FeedPage.Profile(id, null)) }
            val openMention = { name: String -> push(FeedPage.Profile(null, name)) }
            val needSignIn = { android.widget.Toast.makeText(context, FeedText.t(context, "signInToSee"), android.widget.Toast.LENGTH_SHORT).show() }
            when (current) {
                FeedPage.Home -> if (tab == 0) HomePage(store, openPost, openProfile, openMention, needSignIn)
                else SearchPage(store, openPost, openProfile, openMention, needSignIn)
                FeedPage.Search -> SearchPage(store, openPost, openProfile, openMention, needSignIn)
                FeedPage.Settings -> FeedSettingsPage()
                is FeedPage.Post -> PostPage(current, store, openPost, openProfile, openMention, needSignIn)
                is FeedPage.Profile -> ProfilePage(current, store, openPost, openProfile, openMention, needSignIn)
            }
        }
    }
}

@Composable
private fun CenterNote(text: String, retry: (() -> Unit)? = null) {
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(text, style = feedStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (retry != null) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = retry) { Icon(Icons.Rounded.Refresh, null); Spacer(Modifier.width(6.dp)); Text(ft("retry"), style = feedStyle()) }
        }
    }
}

@Composable
private fun HomePage(store: FeedStore, openPost: (FeedPost) -> Unit, openProfile: (String) -> Unit, onMention: (String) -> Unit, needSignIn: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { if (store.posts.isEmpty()) store.refresh() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.FilterChip(selected = !store.following, onClick = { store.showFollowing(false) }, label = { Text(ft("tabForYou"), style = feedStyle()) })
            androidx.compose.material3.FilterChip(selected = store.following, onClick = { store.showFollowing(true) }, label = { Text(ft("homeFollowing"), style = feedStyle()) })
        }
        Box(Modifier.weight(1f)) {
            when {
                store.following && !FeedSession.isSignedIn -> CenterNote(ft("signInToSee"))
                store.posts.isEmpty() && store.isLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                store.posts.isEmpty() && store.loadError != null -> CenterNote(FeedText.message(context, store.loadError!!)) { store.refresh() }
                store.posts.isEmpty() -> CenterNote(ft(if (store.following) "emptyFollowing" else "empty"))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(store.posts, key = { it.id }) { post ->
                        FeedPostRow(post, store, openPost, openProfile, onMention, needSignIn)
                        LaunchedEffect(post.id) { store.loadMoreIfNeeded(post) }
                    }
                    if (store.isLoading) item { Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator() } }
                }
            }
        }
    }
}

@Composable
private fun PostPage(page: FeedPage.Post, store: FeedStore, openPost: (FeedPost) -> Unit, openProfile: (String) -> Unit, onMention: (String) -> Unit, needSignIn: () -> Unit) {
    val context = LocalContext.current
    var post by remember(page.id) { mutableStateOf(page.first) }
    var replies by remember(page.id) { mutableStateOf<List<FeedPost>>(emptyList()) }
    var error by remember(page.id) { mutableStateOf<Throwable?>(null) }
    var gone by remember(page.id) { mutableStateOf(false) }
    var reload by remember(page.id) { mutableIntStateOf(0) }
    LaunchedEffect(page.id, reload) {
        error = null
        try {
            post = store.post(page.id)
            replies = store.replies(page.id)
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: FeedApiError.Rejected) { gone = true }
        catch (e: Exception) { error = e }
    }
    val shown = post
    when {
        gone -> CenterNote(ft("postGone"))
        shown == null && error != null -> CenterNote(FeedText.message(context, error!!)) { reload++ }
        shown == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        else -> LazyColumn(Modifier.fillMaxSize()) {
            item { FeedPostRow(shown, store, {}, openProfile, onMention, needSignIn) }
            if (replies.isNotEmpty()) item { Text(ft("repliesCount", replies.size), Modifier.padding(16.dp, 12.dp), style = feedStyle(MaterialTheme.typography.titleSmall)) }
            else item { Text(ft("noReplies"), Modifier.padding(16.dp), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(replies, key = { it.id }) { FeedPostRow(it, store, openPost, openProfile, onMention, needSignIn) }
        }
    }
}

@Composable
private fun ProfilePage(page: FeedPage.Profile, store: FeedStore, openPost: (FeedPost) -> Unit, openProfile: (String) -> Unit, onMention: (String) -> Unit, needSignIn: () -> Unit) {
    val context = LocalContext.current
    var user by remember(page) { mutableStateOf<FeedUser?>(null) }
    var missing by remember(page) { mutableStateOf(false) }
    var error by remember(page) { mutableStateOf<Throwable?>(null) }
    var reload by remember(page) { mutableIntStateOf(0) }
    var tab by rememberSaveable(page.toString()) { mutableIntStateOf(0) }
    var posts by remember(page) { mutableStateOf<List<FeedPost>?>(null) }
    LaunchedEffect(page, reload) {
        error = null
        try {
            user = if (page.userId != null) store.user(page.userId) else store.user(page.username!!, byName = true)
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: FeedApiError.Rejected) { missing = true }
        catch (e: Exception) { error = e }
    }
    val shown = user
    LaunchedEffect(shown?.id, tab) {
        if (shown == null) return@LaunchedEffect
        posts = null
        posts = runCatching { store.userPosts(shown.id, replies = tab == 1) }.getOrDefault(emptyList())
    }
    when {
        missing -> CenterNote(ft("profileGone"))
        shown == null && error != null -> CenterNote(FeedText.message(context, error!!)) { reload++ }
        shown == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        else -> LazyColumn(Modifier.fillMaxSize()) {
            item {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(shown.username ?: "", style = feedStyle(MaterialTheme.typography.headlineSmall))
                        Text(
                            ft("followersCount", shown.followerCount ?: 0) + "  ·  " + ft("followingCount", shown.followingCount ?: 0),
                            Modifier.padding(top = 4.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FeedAvatar(shown.id, 64.dp, shown.avatarText, shown.avatarVersion, shown.avatarColor)
                }
                if (!shown.bio.isNullOrEmpty()) Box(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) { FeedWordText(shown.bio, onMention = onMention) }
                TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(ft("tabPosts"), style = feedStyle()) })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(ft("tabReplies"), style = feedStyle()) })
                }
            }
            val list = posts
            when {
                list == null -> item { Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() } }
                list.isEmpty() -> item { Text(ft(if (tab == 0) "noPostsYet" else "noReplies"), Modifier.padding(24.dp), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                else -> items(list, key = { it.id }) { FeedPostRow(it, store, openPost, openProfile, onMention, needSignIn) }
            }
        }
    }
}

@Composable
private fun SearchPage(store: FeedStore, openPost: (FeedPost) -> Unit, openProfile: (String) -> Unit, onMention: (String) -> Unit, needSignIn: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<FeedSearchResponse?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    fun run() {
        val q = query.trim().removePrefix("@")
        if (q.isEmpty()) { result = null; return }
        busy = true
        scope.launch { result = runCatching { store.search(q) }.getOrNull(); busy = false }
        keyboard?.hide()
    }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth().padding(16.dp), singleLine = true,
            placeholder = { Text(ft("searchHint"), style = feedStyle()) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { run() }),
        )
        val r = result
        when {
            busy -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
            r != null && r.users.isEmpty() && r.posts.isEmpty() -> CenterNote(ft("searchNothing"))
            r != null -> LazyColumn(Modifier.fillMaxSize()) {
                if (r.users.isNotEmpty()) {
                    item { Text(ft("searchPeople"), Modifier.padding(16.dp, 4.dp), style = feedStyle(MaterialTheme.typography.titleSmall)) }
                    items(r.users, key = { "u" + it.id }) { u ->
                        Row(Modifier.fillMaxWidth().clickable { openProfile(u.id) }.padding(16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FeedAvatar(u.id, 40.dp, u.avatarText, u.avatarVersion, u.avatarColor)
                            Spacer(Modifier.width(12.dp))
                            Text(u.username ?: "", style = feedStyle(MaterialTheme.typography.titleSmall))
                        }
                    }
                    item { HorizontalDivider() }
                }
                if (r.posts.isNotEmpty()) {
                    item { Text(ft("searchPosts"), Modifier.padding(16.dp, 8.dp), style = feedStyle(MaterialTheme.typography.titleSmall)) }
                    items(r.posts, key = { "p" + it.id }) { FeedPostRow(it, store, openPost, openProfile, onMention, needSignIn) }
                }
            }
        }
    }
}
