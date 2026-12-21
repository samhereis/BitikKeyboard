package com.shoktuk.shoktukkeyboard.project.feed

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.zIndex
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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.DisposableEffect

/** The Feed (Bitme) tab. Has its own little back stack, so the app's bottom bar stays where it is. */
@Composable
fun FeedRoot(openSettings: Boolean = false, onSettingsClosed: () -> Unit = {}) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { FeedSettings.init(context); FeedSession.init(context) }
    // The letters the Feed accepts are downloaded when it opens (see FeedScript.refreshRules).
    LaunchedEffect(Unit) { FeedScript.refreshRules(context) }
    val store: FeedStore = viewModel()
    var stack by remember { mutableStateOf(listOf<FeedPage>()) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var reportTarget by remember { mutableStateOf<Pair<FeedPost?, String>?>(null) }
    var editTarget by remember { mutableStateOf<FeedPost?>(null) }
    LaunchedEffect(openSettings) { if (openSettings) { stack = stack + FeedPage.Settings; onSettingsClosed() } }
    LaunchedEffect(FeedSession.token) { if (FeedSession.isSignedIn) store.loadMe() }
    // Notifications: once somebody is signed in with a name, the system permission is asked (once) and this phone is registered.
    val askPermission = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { FeedPush.register() }
    LaunchedEffect(FeedSession.user?.id, FeedSession.user?.username) {
        FeedPush.init(context)
        if (FeedSession.user?.username != null) {
            if (FeedPush.shouldAskPermission(context)) { FeedPush.markAsked(); askPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS) } else FeedPush.register()
        }
    }
    // A tapped notification opens the post (or the person who followed).
    LaunchedEffect(FeedPush.pending) {
        val (kind, postId, userId) = FeedPush.pending ?: return@LaunchedEffect
        FeedPush.pending = null
        when {
            kind == "follow" && userId != null -> stack = stack + FeedPage.Profile(userId, null)
            postId != null -> stack = stack + FeedPage.Post(postId, null)
            else -> tab = 3
        }
    }

    BackHandler(enabled = stack.isNotEmpty()) { stack = stack.dropLast(1) }
    val nav = remember {
        FeedNav(
            openPost = { p -> stack = stack + FeedPage.Post(p.id, p) },
            reply = { p -> stack = stack + FeedPage.Post(p.id, p, focusReply = FeedSession.isSignedIn) },
            openProfile = { id -> stack = stack + FeedPage.Profile(id, null) },
            openMention = { name -> stack = stack + FeedPage.Profile(null, name) },
            push = { page -> stack = stack + page },
            back = { stack = stack.dropLast(1) },
            report = { post, userId -> reportTarget = post to userId },
            edit = { editTarget = it },
            needSignIn = { android.widget.Toast.makeText(context, FeedText.t(context, "signInToSee"), android.widget.Toast.LENGTH_SHORT).show() },
        )
    }
    // Compose, Edit profile and Account slide up as sheets over whatever is below, like iOS.
    val sheet = stack.lastOrNull()?.takeIf { it is FeedPage.Compose || it == FeedPage.EditProfile || it == FeedPage.Account }
    val current = stack.lastOrNull { it !is FeedPage.Compose && it != FeedPage.EditProfile && it != FeedPage.Account }
    // The app's top bar follows: a title and a back button while a page is open over the tabs.
    val titles = mapOf("post" to ft("postTitle"), "blocked" to ft("blockedPeople"), "settings" to ft("settings"), "followers" to ft("followersTitle"), "following" to ft("followingTitle"))
    SideEffect {
        FeedChrome.canGoBack = current != null
        FeedChrome.goBack = { stack = stack.dropLast(1) }
        FeedChrome.title = when (current) {
            is FeedPage.Post -> titles["post"]
            FeedPage.Blocked -> titles["blocked"]
            FeedPage.Settings -> titles["settings"]
            else -> null
        }
    }
    DisposableEffect(Unit) { onDispose { FeedChrome.canGoBack = false; FeedChrome.title = null } }
    // Asks what is new for the dot on the Activity tab (again whenever the person moves to another tab).
    LaunchedEffect(FeedSession.user?.id, tab) { store.refreshActivity(context) }

    Column(Modifier.fillMaxSize()) {
        if (current == null) {
            FeedTabStrip(
                selected = tab,
                unseen = store.hasUnseenActivity && tab != 3,
                onSelect = { tab = it },
                onCompose = { if (FeedSession.isSignedIn) nav.push(FeedPage.Compose()) else tab = 3 },
            )
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }
        Box(Modifier.weight(1f)) {
            when (current) {
                null -> when (tab) {
                    0 -> HomePage(store, nav)
                    1 -> SearchPage(store, nav)
                    3 -> if (FeedSession.isSignedIn) FeedActivityPage(store, nav) else FeedSignInCard()
                    else -> if (FeedSession.isSignedIn) ProfilePage(FeedPage.Profile(FeedSession.user?.id, null), store, nav) else FeedSignInCard()
                }
                FeedPage.Settings -> FeedSettingsPage()
                FeedPage.Blocked -> FeedPeopleList({ store.blockedUsers() }, "noBlocked", nav) { u, reload ->
                    val scope = rememberCoroutineScope()
                    OutlinedButton({ scope.launch { if (store.unblock(u.id)) reload() } }) { Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text(ft("unblock"), style = feedStyle()) }
                }
                FeedPage.EditProfile, is FeedPage.Compose, FeedPage.Account -> Unit
                is FeedPage.Post -> PostPage(current, store, nav)
                is FeedPage.Profile -> ProfilePage(current, store, nav)
                is FeedPage.FollowList -> FeedFollowListPage(current.userId, current.followers, store, nav)
            }
        }
    }
    when (sheet) {
        is FeedPage.Compose -> FeedComposePage(store, nav, sheet)
        FeedPage.EditProfile -> FeedEditProfilePage(store, nav)
        FeedPage.Account -> FeedAccountPage(store, nav)
        else -> Unit
    }
    if (FeedSession.isSignedIn && FeedSession.user?.username == null) FeedChooseNameDialog(store)
    reportTarget?.let { (post, userId) -> FeedReportDialog(post, userId, store) { reportTarget = null } }
    editTarget?.let { post -> FeedEditPostDialog(post, store) { editTarget = null } }
}

@Composable
private fun CenterNote(text: String, retry: (() -> Unit)? = null, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        // Like iOS: a quiet icon above the words.
        if (icon != null) { Icon(icon, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)); Spacer(Modifier.height(14.dp)) }
        Text(text, style = feedStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (retry != null) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = retry) { Icon(Icons.Rounded.Refresh, null); Spacer(Modifier.width(6.dp)); Text(ft("retry"), style = feedStyle()) }
        }
    }
}

/** Change the words of your own post (the server only allows it for 15 minutes). A sheet, like iOS. */
@Composable
private fun FeedEditPostDialog(post: FeedPost, store: FeedStore, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf(post.text) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val bad = FeedScript.disallowed(text)
    val ink = MaterialTheme.colorScheme.onSurface
    val canSave = !busy && bad.isEmpty() && (text.isNotBlank() || post.images.orEmpty().isNotEmpty() || post.video != null)
    FeedSheet(ft("edit"), onClose = onDone, trailing = {
        FeedCircleButton("Save", {
            busy = true
            scope.launch { try { store.edit(context, post, text.trim()); onDone() } catch (e: Exception) { error = FeedText.message(context, e); busy = false } }
        }, enabled = canSave) { Icon(Icons.Filled.Check, null, Modifier.size(22.dp)) }
    }) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            FeedLetterWarning(text)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ink.copy(alpha = 0.07f)).padding(16.dp)) {
                androidx.compose.foundation.text.BasicTextField(
                    text, { text = it.take(FeedConfig.maxPostLength) }, Modifier.fillMaxWidth().heightIn(min = 140.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FeedFont.post, fontSize = 17.sp, color = ink), cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
                    visualTransformation = FeedDisallowedTransformation(FeedRed),
                )
            }
            if (error != null) Text(error!!, Modifier.padding(top = 8.dp, start = 4.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun HomePage(store: FeedStore, nav: FeedNav) {
    val context = LocalContext.current
    LaunchedEffect(FeedSession.token) { store.refresh() }
    // While a pull-down reload runs, the screen stays as it is (the pull spinner shows), so the pull container is not swapped out mid-load.
    var pulling by remember { mutableStateOf(false) }
    val pullRefresh: suspend () -> Unit = {
        pulling = true
        try { store.refresh(); kotlinx.coroutines.delay(200); androidx.compose.runtime.snapshotFlow { store.isLoading }.first { !it } } finally { pulling = false }
    }
    Column(Modifier.fillMaxSize()) {
        FeedSegments(listOf(ft("tabForYou"), ft("homeFollowing")), if (store.following) 1 else 0) { store.showFollowing(it == 1) }
        Box(Modifier.weight(1f)) {
            when {
                store.following && !FeedSession.isSignedIn -> FeedSignInCard()
                store.posts.isEmpty() && store.isLoading && !pulling -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                // Like iOS, the empty and error screens can be pulled down to load again too.
                store.posts.isEmpty() && store.loadError != null -> FeedPullRefresh(pullRefresh) { LazyColumn(Modifier.fillMaxSize()) { item { Box(Modifier.fillParentMaxSize()) {
                    CenterNote(FeedText.message(context, store.loadError!!), { store.refresh() }, Icons.Outlined.WifiOff)
                } } } }
                store.posts.isEmpty() -> FeedPullRefresh(pullRefresh) { LazyColumn(Modifier.fillMaxSize()) { item { Box(Modifier.fillParentMaxSize()) {
                    CenterNote(ft(if (store.following) "emptyFollowing" else "empty"), icon = if (store.following) Icons.Outlined.Groups else Icons.Outlined.ChatBubbleOutline)
                } } } }
                else -> FeedPullRefresh(pullRefresh) { LazyColumn(Modifier.fillMaxSize()) {
                    items(store.posts, key = { it.id }) { post ->
                        FeedPostRow(post, store, nav)
                        LaunchedEffect(post.id) { store.loadMoreIfNeeded(post) }
                    }
                    if (store.isLoading) item { Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator() } }
                } }
            }
        }
    }
}

@Composable
private fun PostPage(page: FeedPage.Post, store: FeedStore, rootNav: FeedNav) {
    val context = LocalContext.current
    // The comment button on this page only focuses the reply bar (we are already here); each tap raises the tick.
    var focusTick by remember { mutableStateOf(0) }
    val nav = remember(rootNav) { rootNav.withReply { focusTick++ } }
    var post by remember(page.id) { mutableStateOf(page.first) }
    var replies by remember(page.id) { mutableStateOf<List<FeedPost>>(emptyList()) }
    // What this post is a reply to (empty for a top-level post), oldest first.
    var ancestors by remember(page.id) { mutableStateOf<List<FeedPost>>(emptyList()) }
    var error by remember(page.id) { mutableStateOf<Throwable?>(null) }
    var gone by remember(page.id) { mutableStateOf(false) }
    var reload by remember(page.id) { mutableIntStateOf(0) }
    var newestFirst by rememberSaveable(page.id) { mutableStateOf(false) }
    LaunchedEffect(page.id, reload, store.postedTick) {
        error = null
        try {
            val fresh = store.post(page.id)
            post = fresh
            replies = store.replies(page.id)
            ancestors = if (fresh.parentId == null) emptyList() else runCatching { store.ancestors(page.id) }.getOrDefault(emptyList())
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: FeedApiError.Rejected) { gone = true }
        catch (e: Exception) { error = e }
    }
    val shown = post
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            when {
                gone -> CenterNote(ft("postGone"))
                shown == null && error != null -> CenterNote(FeedText.message(context, error!!), { reload++ }, Icons.Outlined.WifiOff)
                shown == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                else -> {
                    // The author's own replies under their post are its continuations, joined by a line; the rest are replies.
                    val continuations = replies.filter { it.userId == shown.userId }
                    val others = replies.filter { it.userId != shown.userId }
                    val scope = androidx.compose.runtime.rememberCoroutineScope()
                    var following by remember(shown.userId) { mutableStateOf(false) }
                    val notMine = shown.userId != FeedSession.user?.id
                    LaunchedEffect(shown.userId, FeedSession.user) {
                        if (notMine && FeedSession.isSignedIn) runCatching { store.user(shown.userId) }.onSuccess { following = it.followedByMe == true }
                    }
                    val pill: (@Composable () -> Unit)? = if (!notMine) null else ({
                        FeedFollowPill(following) {
                            if (!FeedSession.isSignedIn) nav.needSignIn()
                            else scope.launch { store.setFollowing(!following, shown.userId)?.let { following = it.followedByMe } }
                        }
                    })
                    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                    // Like Threads, the page opens on the post itself, with what it answers just above.
                    LaunchedEffect(ancestors.size) { if (ancestors.isNotEmpty()) listState.scrollToItem(ancestors.size) }
                    FeedPullRefresh({ reload++; kotlinx.coroutines.delay(700) }) { LazyColumn(Modifier.fillMaxSize(), state = listState) {
                        itemsIndexed(ancestors, key = { _, it -> "up-" + it.id }) { _, parent -> FeedPostRow(parent, store, nav, showDivider = false, lineBelow = true) }
                        item { FeedPostRow(shown, store, nav.withoutOpenPost(), showDivider = continuations.isEmpty(), large = true, lineAbove = ancestors.isNotEmpty(), lineBelow = continuations.isNotEmpty(), follow = pill) }
                        itemsIndexed(continuations, key = { _, it -> it.id }) { i, part ->
                            val last = i == continuations.lastIndex
                            FeedPostRow(part, store, nav.withoutOpenPost(), showDivider = last, large = true, lineAbove = true, lineBelow = !last)
                        }
                        if (others.isNotEmpty()) item {
                            // "Top ⌄" on the left (a menu to switch to the newest), the number of replies on the right, like Threads and iOS.
                            var menu by remember { mutableStateOf(false) }
                            Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box {
                                    Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable { menu = true }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(ft(if (newestFirst) "sortNew" else "sortTop"), style = feedStyle(MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.SemiBold))
                                        Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(20.dp))
                                    }
                                    DropdownMenu(menu, { menu = false }) {
                                        DropdownMenuItem(text = { Text(ft("sortTop"), style = feedStyle()) }, onClick = { newestFirst = false; menu = false })
                                        DropdownMenuItem(text = { Text(ft("sortNew"), style = feedStyle()) }, onClick = { newestFirst = true; menu = false })
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Text(ft("repliesCount", others.size), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        else if (continuations.isEmpty()) item { Text(ft("noReplies"), Modifier.padding(16.dp), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        // Top: most liked first (equal likes keep the order they were written in). Newest: the latest first.
                        val ordered = if (newestFirst) others.sortedByDescending { it.createdAt } else others.sortedByDescending { it.likeCount }
                        items(ordered, key = { it.id }) { FeedPostRow(it, store, nav) }
                    } }
                }
            }
        }
        if (shown != null && FeedSession.isSignedIn) FeedReplyBar(shown, store, startFocused = page.focusReply, focusTick = focusTick, onExpand = { draft -> nav.push(FeedPage.Compose(shown, draft)) }) { reload++ }
    }
}

@Composable
private fun ProfilePage(page: FeedPage.Profile, store: FeedStore, nav: FeedNav) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var user by remember(page) { mutableStateOf<FeedUser?>(null) }
    var missing by remember(page) { mutableStateOf(false) }
    var error by remember(page) { mutableStateOf<Throwable?>(null) }
    var reload by remember(page) { mutableIntStateOf(0) }
    var tab by rememberSaveable(page.toString()) { mutableIntStateOf(0) }
    var posts by remember(page) { mutableStateOf<List<FeedPost>?>(null) }
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(page, reload, FeedSession.user) {
        error = null
        try {
            user = if (page.userId != null) store.user(page.userId) else store.user(page.username!!, byName = true)
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: FeedApiError.Rejected) { missing = true }
        catch (e: Exception) { error = e }
    }
    val shown = user
    val mine = shown != null && shown.id == FeedSession.user?.id
    LaunchedEffect(shown?.id, tab) {
        if (shown == null) return@LaunchedEffect
        posts = null
        posts = runCatching {
            // Media: everything of theirs (bitmes and replies) that has a photo, newest first.
            if (tab == 2) (store.userPosts(shown.id, replies = false) + store.userPosts(shown.id, replies = true)).filter { !it.images.isNullOrEmpty() || it.video != null }.sortedByDescending { it.createdAt }
            else store.userPosts(shown.id, replies = tab == 1)
        }.getOrDefault(emptyList())
    }
    // Replies tab: the post each reply answers (its direct parent) is shown above it, joined by a thread line, like Threads.
    var parents by remember(page) { mutableStateOf<Map<String, FeedPost>>(emptyMap()) }
    LaunchedEffect(posts, tab) {
        val replies = posts
        if (tab != 1 || replies == null) { parents = emptyMap(); return@LaunchedEffect }
        parents = kotlinx.coroutines.coroutineScope {
            replies.filter { it.parentId != null }
                .map { r -> async { r.id to runCatching { store.ancestors(r.id) }.getOrNull()?.lastOrNull() } }
                .awaitAll().mapNotNull { (id, parent) -> parent?.let { id to it } }.toMap()
        }
    }
    // Up to three of their followers, drawn overlapping before "N followers" like on iOS and Threads.
    var followerFaces by remember(page) { mutableStateOf<List<FeedUser>>(emptyList()) }
    var viewer by remember(page) { mutableStateOf(false) }
    LaunchedEffect(shown?.id, shown?.followerCount) {
        followerFaces = if (shown != null && (shown.followerCount ?: 0) > 0) store.followList(shown.id, true).orEmpty().take(3) else emptyList()
    }
    when {
        missing -> CenterNote(ft("profileGone"))
        shown == null && error != null -> CenterNote(FeedText.message(context, error!!), { reload++ }, Icons.Outlined.WifiOff)
        shown == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        else -> FeedPullRefresh({ reload++; kotlinx.coroutines.delay(700) }) { LazyColumn(Modifier.fillMaxSize()) {
            item {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(shown.username ?: "", style = feedStyle(MaterialTheme.typography.headlineMedium).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (followerFaces.isNotEmpty()) {
                                Box(Modifier.padding(end = 8.dp).width((22 + 14 * (followerFaces.size - 1)).dp).clickable { nav.push(FeedPage.FollowList(shown.id, true)) }) {
                                    followerFaces.forEachIndexed { index, person ->
                                        Box(Modifier.offset(x = (14 * index).dp).zIndex((3 - index).toFloat()).border(2.dp, MaterialTheme.colorScheme.background, CircleShape)) {
                                            FeedAvatar(person.id, 22.dp, person.avatarText, person.avatarVersion, person.avatarColor)
                                        }
                                    }
                                }
                            }
                            Text(ft("followersCount", shown.followerCount ?: 0), Modifier.clickable { nav.push(FeedPage.FollowList(shown.id, true)) }, style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("  ·  ", style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(ft("followingCount", shown.followingCount ?: 0), Modifier.clickable { nav.push(FeedPage.FollowList(shown.id, false)) }, style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Box(Modifier.clip(CircleShape).clickable { viewer = true }) { FeedAvatar(shown.id, 76.dp, shown.avatarText, shown.avatarVersion, shown.avatarColor) }
                    if (viewer) FeedAvatarViewer(shown) { viewer = false }
                }
                if (!shown.bio.isNullOrEmpty()) Box(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp)) { FeedWordText(shown.bio, onMention = nav.openMention) }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (mine) {
                        Row(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)).clickable { nav.push(FeedPage.EditProfile) },
                            Arrangement.Center, Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Edit, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(ft("editProfile"), style = feedStyle(MaterialTheme.typography.labelLarge).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                        }
                        Box(Modifier.width(56.dp).height(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)).clickable { nav.push(FeedPage.Account) }, Alignment.Center) {
                            Icon(Icons.Outlined.AccountCircle, ft("account"))
                        }
                    } else if (shown.blockedByMe == true) {
                        Text(ft("blockedPerson"), Modifier.weight(1f), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton({ scope.launch { if (store.unblock(shown.id)) reload++ } }) { Text(ft("unblock"), style = feedStyle()) }
                    } else {
                        val following = shown.followedByMe == true
                        val body: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = { Text(ft(if (following) "following" else "follow"), style = feedStyle()) }
                        val click = {
                            if (!FeedSession.isSignedIn) nav.needSignIn()
                            else scope.launch { store.setFollowing(!following, shown.id)?.let { r -> user = shown.copy(followedByMe = r.followedByMe, followerCount = r.followerCount) } }
                            Unit
                        }
                        Row(
                            Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (following) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f) else MaterialTheme.colorScheme.onSurface)
                                .clickable(onClick = click),
                            Arrangement.Center, Alignment.CenterVertically,
                        ) {
                            val tint = if (following) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.background
                            Icon(if (following) Icons.Filled.Check else Icons.Filled.PersonAdd, null, Modifier.size(18.dp), tint = tint)
                            Spacer(Modifier.width(8.dp))
                            Text(ft(if (following) "following" else "follow"), style = feedStyle(MaterialTheme.typography.labelLarge), color = tint)
                        }
                        Box {
                            Box(Modifier.width(44.dp).height(38.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)).clickable { menu = true }, Alignment.Center) { Icon(Icons.Filled.MoreHoriz, null) }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text(ft("report"), style = feedStyle()) }, onClick = { menu = false; if (FeedSession.isSignedIn) nav.report(null, shown.id) else nav.needSignIn() })
                                DropdownMenuItem(text = { Text(ft("block"), style = feedStyle(), color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; if (FeedSession.isSignedIn) scope.launch { if (store.block(shown.id)) reload++ } else nav.needSignIn() })
                            }
                        }
                    }
                }
                FeedTitleTabs(listOf(ft("tabPosts"), ft("tabReplies"), ft("tabMedia")), tab) { tab = it }
            }
            val list = posts?.filter { !store.isDeleted(it.id) }
            when {
                list == null -> item { Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() } }
                list.isEmpty() -> item { Text(ft(when (tab) { 0 -> if (mine) "noMine" else "noPostsYet"; 1 -> "noReplies"; else -> "noMedia" }), Modifier.padding(24.dp), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                else -> items(list, key = { it.id }) { post ->
                    val parent = if (tab == 1) parents[post.id] else null
                    if (parent != null) {
                        FeedPostRow(parent, store, nav, showDivider = false, lineBelow = true)
                        FeedPostRow(post, store, nav, lineAbove = true)
                    } else FeedPostRow(post, store, nav, showReplyingTo = tab == 1)
                }
            }
        } }
    }
}

@Composable
private fun SearchPage(store: FeedStore, nav: FeedNav) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("FeedSearch", android.content.Context.MODE_PRIVATE) }
    var query by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<FeedSearchResponse?>(null) }
    var busy by remember { mutableStateOf(false) }
    var recent by remember { mutableStateOf(prefs.getString("recent", "").orEmpty().split("\n").filter { it.isNotBlank() }) }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val trimmed = query.trim().removePrefix("@")
    fun remember(term: String) {
        if (term.isBlank()) return
        recent = (listOf(term) + recent.filter { !it.equals(term, ignoreCase = true) }).take(10)
        prefs.edit().putString("recent", recent.joinToString("\n")).apply()
    }
    // Searches while typing, a moment after the last key.
    LaunchedEffect(trimmed) {
        if (trimmed.isEmpty()) { result = null; busy = false; return@LaunchedEffect }
        busy = true
        kotlinx.coroutines.delay(350)
        result = runCatching { store.search(trimmed) }.getOrNull()
        busy = false
    }
    val ink = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).height(44.dp).clip(RoundedCornerShape(14.dp)).background(ink.copy(alpha = 0.08f)).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text(ft("tabSearch"), style = feedStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                androidx.compose.foundation.text.BasicTextField(
                    query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FeedFont.post, fontSize = 17.sp, color = ink),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { remember(trimmed); keyboard?.hide() }),
                )
            }
            if (query.isNotEmpty()) Icon(Icons.Filled.Cancel, null, Modifier.size(20.dp).clickable { query = "" }, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val r = result
        when {
            trimmed.isEmpty() -> if (recent.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Outlined.Search, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Spacer(Modifier.height(14.dp))
                    Text(ft("searchHint"), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ft("searchRecent"), Modifier.weight(1f), style = feedStyle(MaterialTheme.typography.titleMedium))
                    Row(Modifier.clickable { recent = emptyList(); prefs.edit().remove("recent").apply() }, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Cancel, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(ft("searchClear"), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recent.forEach { term ->
                        Text(term, Modifier.clip(CircleShape).background(ink.copy(alpha = 0.08f)).clickable { query = term }.padding(horizontal = 14.dp, vertical = 8.dp),
                            style = feedStyle().copy(fontFamily = FeedFont.post), maxLines = 1)
                    }
                }
            }
            r == null && busy -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
            r == null -> CenterNote(ft("searchNothing"), icon = Icons.Outlined.Search)
            r.users.isEmpty() && r.posts.isEmpty() -> if (busy) Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() } else CenterNote(ft("searchNothing"), icon = Icons.Outlined.Search)
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (r.users.isNotEmpty()) {
                    item { Text(ft("searchPeople"), Modifier.padding(16.dp, 8.dp), style = feedStyle(MaterialTheme.typography.titleSmall), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(r.users, key = { "u" + it.id }) { u ->
                        Row(Modifier.fillMaxWidth().clickable { remember(trimmed); nav.openProfile(u.id) }.padding(16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FeedAvatar(u.id, 40.dp, u.avatarText, u.avatarVersion, u.avatarColor)
                            Spacer(Modifier.width(12.dp))
                            Text(u.username ?: "", style = feedStyle(MaterialTheme.typography.titleSmall))
                        }
                    }
                }
                if (r.posts.isNotEmpty()) {
                    item { Text(ft("searchPosts"), Modifier.padding(16.dp, 8.dp), style = feedStyle(MaterialTheme.typography.titleSmall), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(r.posts, key = { "p" + it.id }) { FeedPostRow(it, store, nav) }
                }
            }
        }
    }
}

/** A pill with two or more choices; the chosen one is filled (For you / Following). */
@Composable
fun FeedSegments(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), Alignment.Center) {
        Row(Modifier.clip(CircleShape).background(ink.copy(alpha = 0.08f)).padding(3.dp)) {
            titles.forEachIndexed { index, title ->
                val on = index == selected
                Box(
                    Modifier.clip(CircleShape).background(if (on) ink else Color.Transparent).clickable { onSelect(index) }.padding(horizontal = 22.dp, vertical = 8.dp),
                    Alignment.Center,
                ) {
                    Text(title, style = feedStyle(MaterialTheme.typography.titleSmall), color = if (on) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Threads/iOS-style tabs: small icons, a short underline in the text colour under the chosen one, the compose pill in the middle. */
@Composable
private fun FeedTabStrip(selected: Int, unseen: Boolean, onSelect: (Int) -> Unit, onCompose: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    val me = FeedSession.user
    @Composable
    fun androidx.compose.foundation.layout.RowScope.Slot(index: Int, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
        Column(
            Modifier.weight(1f).semantics { contentDescription = label }.clickable(onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.padding(top = 6.dp).height(30.dp), Alignment.Center) { content() }
            Spacer(Modifier.height(6.dp))
            // The same 2 dp line under every slot, so the icons line up; only the chosen tab's is drawn.
            Box(Modifier.fillMaxWidth().height(2.dp).background(if (index == selected) ink else Color.Transparent))
        }
    }
    Row(Modifier.fillMaxWidth()) {
        Slot(0, ft("tabFeed"), { onSelect(0) }) { Icon(if (selected == 0) Icons.Filled.Home else Icons.Outlined.Home, null, Modifier.size(24.dp), tint = if (selected == 0) ink else MaterialTheme.colorScheme.onSurfaceVariant) }
        Slot(1, ft("tabSearch"), { onSelect(1) }) { Icon(if (selected == 1) Icons.Filled.Search else Icons.Outlined.Search, null, Modifier.size(24.dp), tint = if (selected == 1) ink else MaterialTheme.colorScheme.onSurfaceVariant) }
        Slot(2, ft("compose"), onCompose) {
            Box(Modifier.size(width = 44.dp, height = 30.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant), Alignment.Center) {
                Icon(Icons.Filled.Add, null, Modifier.size(20.dp), tint = ink)
            }
        }
        Slot(3, ft("tabActivity"), { onSelect(3) }) {
            androidx.compose.material3.BadgedBox(badge = { if (unseen) androidx.compose.material3.Badge() }) {
                Icon(if (selected == 3) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, null, Modifier.size(24.dp), tint = if (selected == 3) ink else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Slot(4, ft("tabProfile"), { onSelect(4) }) {
            // Your own picture, like on iOS; the person icon before signing in.
            if (me != null) Box(Modifier.border(if (selected == 4) 1.5.dp else 0.dp, ink, CircleShape).padding(2.dp)) { FeedAvatar(me.id, 26.dp, me.avatarText, me.avatarVersion, me.avatarColor) }
            else Icon(if (selected == 4) Icons.Filled.Person else Icons.Outlined.PersonOutline, null, Modifier.size(24.dp), tint = if (selected == 4) ink else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Tabs that are plain words (Bitmes / Replies): the chosen one is darker and bold, with the same short underline as the icon tabs. */
@Composable
private fun FeedTitleTabs(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        titles.forEachIndexed { index, title ->
            Column(Modifier.weight(1f).clickable { onSelect(index) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    title, Modifier.padding(top = 10.dp),
                    style = feedStyle(MaterialTheme.typography.bodyMedium).copy(fontWeight = if (index == selected) FontWeight.SemiBold else FontWeight.Normal),
                    color = if (index == selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).background(if (index == selected) MaterialTheme.colorScheme.onSurface else Color.Transparent))
            }
        }
    }
}
