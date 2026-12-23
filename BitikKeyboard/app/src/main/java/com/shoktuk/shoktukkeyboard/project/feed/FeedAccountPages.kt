package com.shoktuk.shoktukkeyboard.project.feed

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

/** Allowed in a username: Latin letters, digits, "." and "_" (3-24, no ".." and no "." at either end). Mirror of isValidUsername in the Worker. */
object FeedUsername {
    fun sanitize(text: String) = text.filter { it in '0'..'9' || it in 'A'..'Z' || it in 'a'..'z' || it == '.' || it == '_' }.take(24)
    fun isValid(name: String) = name.length in 3..24 && sanitize(name) == name && !name.contains("..") && !name.startsWith(".") && !name.endsWith(".")
}

/** The sign-in card shown in place of a page that needs an account. */
@Composable
fun FeedSignInCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        androidx.compose.material3.Icon(Icons.Filled.Forum, null, Modifier.size(44.dp))
        Spacer(Modifier.height(16.dp))
        Text(ft("signInTitle"), style = feedStyle(MaterialTheme.typography.headlineSmall).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Text(ft("signInBody"), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        if (FeedSignIn.busy) CircularProgressIndicator()
        else {
            if (FeedSignIn.googleAvailable) {
                // Google's own look: the four-colour G, a neutral fill with a thin outline, medium-weight text (like iOS).
                val dark = androidx.compose.foundation.isSystemInDarkTheme()
                val fill = if (dark) androidx.compose.ui.graphics.Color(0xFF131314) else androidx.compose.ui.graphics.Color.White
                val outline = if (dark) androidx.compose.ui.graphics.Color(0xFF8E918F) else androidx.compose.ui.graphics.Color(0xFF747775)
                val label = if (dark) androidx.compose.ui.graphics.Color(0xFFE3E3E3) else androidx.compose.ui.graphics.Color(0xFF1F1F1F)
                OutlinedButton(
                    { scope.launch { FeedSignIn.withGoogle(context) } }, Modifier.fillMaxWidth().height(50.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = fill, contentColor = label),
                    border = androidx.compose.foundation.BorderStroke(1.dp, outline),
                ) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.shoktuk.shoktukkeyboard.R.drawable.feed_google_g), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(ft("signInGoogle"), style = feedStyle().copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, fontSize = 17.sp))
                }
            }
            if (FeedSignIn.appleAvailable) {
                Spacer(Modifier.height(10.dp))
                Button({ FeedSignIn.startApple(context) }, Modifier.fillMaxWidth().height(50.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.background)) {
                    androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(com.shoktuk.shoktukkeyboard.R.drawable.feed_apple_logo), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(ft("signInApple"), style = feedStyle().copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, fontSize = 17.sp))
                }
            }
            if (!FeedSignIn.googleAvailable && !FeedSignIn.appleAvailable) Text(ft("notConfigured"), style = feedStyle(), color = MaterialTheme.colorScheme.error)
        }
        FeedSignIn.error?.let { Spacer(Modifier.height(10.dp)); Text(FeedText.message(context, it), style = feedStyle(), color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(16.dp))
        Text(ft("terms"), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton({ uriHandler.openUri(FeedConfig.termsUrl) }) { Text(ft("termsLink"), style = feedStyle().copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)) }
            Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton({ uriHandler.openUri(FeedConfig.privacyPolicyUrl) }) { Text(ft("privacyLink"), style = feedStyle().copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)) }
        }
    }
}

/** Right after the first sign-in the person has no username yet: a full page asks for one and can't be dismissed, like iOS. */
@Composable
fun FeedChooseNameDialog(store: FeedStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onSurface
    val canSave = FeedUsername.isValid(name) && !busy
    androidx.compose.ui.window.Dialog(
        onDismissRequest = {},
        properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(ft("chooseName"), style = feedStyle(MaterialTheme.typography.headlineSmall).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(16.dp)).background(ink.copy(alpha = 0.07f)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("@", style = feedStyle(MaterialTheme.typography.titleMedium), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        name, { name = FeedUsername.sanitize(it); error = null }, Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FeedFont.ui, fontSize = 20.sp, color = ink), cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = androidx.compose.ui.text.input.KeyboardType.Ascii),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(ft("nameHint"), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                if (error != null) { Spacer(Modifier.height(16.dp)); Text(error!!, style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier.fillMaxWidth().height(50.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (canSave) ink else ink.copy(alpha = 0.1f))
                        .clickable(enabled = canSave) {
                            busy = true; error = null
                            scope.launch {
                                try { store.updateMe(mapOf("username" to name)) } catch (e: Exception) { error = FeedText.message(context, e) }
                                busy = false
                            }
                        },
                    Alignment.Center,
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.background)
                    else Text(ft("save"), style = feedStyle(MaterialTheme.typography.titleSmall).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = if (canSave) MaterialTheme.colorScheme.background else ink.copy(alpha = 0.4f))
                }
                // A way out if they signed in by mistake (iOS has its own sign-out in Settings).
                TextButton({ store.signOut() }, Modifier.padding(top = 8.dp)) { Text(ft("signOut"), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

@Composable
fun FeedAccountPage(store: FeedStore, nav: FeedNav) {
    val user = FeedSession.user
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val ink = MaterialTheme.colorScheme.onSurface
    val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(ink.copy(alpha = 0.07f))
    FeedSheet(ft("account"), onClose = nav.back) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(card.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (user != null) FeedAvatar(user.id, 52.dp, user.avatarText, user.avatarVersion, user.avatarColor)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(ft("signedInAs"), style = feedStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(user?.username ?: "", style = feedStyle(MaterialTheme.typography.titleLarge).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                }
            }
            Column(card) {
                AccountRow(ft("blockedPeople"), Icons.Outlined.Block, chevron = true) { nav.push(FeedPage.Blocked) }
                HorizontalDivider(Modifier.padding(start = 56.dp), color = ink.copy(alpha = 0.1f))
                AccountRow(ft("signOut"), Icons.Outlined.Logout) { store.signOut(); nav.back() }
            }
            Column(card) { AccountRow(ft("deleteAccount"), Icons.Outlined.DeleteOutline, danger = true) { confirmDelete = true } }
            Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton({ uriHandler.openUri(FeedConfig.termsUrl) }) { Text(ft("termsLink"), style = feedStyle(MaterialTheme.typography.bodySmall)) }
                TextButton({ uriHandler.openUri(FeedConfig.privacyPolicyUrl) }) { Text(ft("privacyLink"), style = feedStyle(MaterialTheme.typography.bodySmall)) }
            }
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(ft("deleteAccount"), style = feedStyle(MaterialTheme.typography.titleMedium)) },
        text = { Text(ft("deleteAccountBody"), style = feedStyle()) },
        confirmButton = { TextButton({ confirmDelete = false; scope.launch { if (store.deleteAccount()) nav.back() } }) { Text(ft("delete"), style = feedStyle(), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text(ft("cancel"), style = feedStyle()) } },
    )
}

@Composable
private fun AccountRow(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, danger: Boolean = false, chevron: Boolean = false, onClick: () -> Unit) {
    val tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, Modifier.size(24.dp), tint = tint); Spacer(Modifier.width(16.dp)) }
        Text(title, Modifier.weight(1f), style = feedStyle(MaterialTheme.typography.bodyLarge), color = tint)
        if (chevron) Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A list of people (followers, following, blocked), loaded by [load]. [action] is a button on each row, e.g. Unblock. */
@Composable
fun FeedPeopleList(load: suspend () -> List<FeedUser>?, emptyKey: String, nav: FeedNav, action: (@Composable (FeedUser, () -> Unit) -> Unit)? = null) {
    var people by remember { mutableStateOf<List<FeedUser>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(reload) { failed = false; people = load(); failed = people == null }
    val list = people
    when {
        failed -> Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(ft("failed"), style = feedStyle()); Spacer(Modifier.height(12.dp)); Button({ reload++ }) { Text(ft("retry"), style = feedStyle()) }
        }
        list == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        list.isEmpty() -> Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(if (emptyKey == "noBlocked") Icons.Outlined.Block else Icons.Outlined.Groups, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            Spacer(Modifier.height(12.dp))
            Text(ft(emptyKey), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        else -> FeedPullRefresh({ reload++; kotlinx.coroutines.delay(700) }) { LazyColumn(Modifier.fillMaxSize()) {
            items(list, key = { it.id }) { u ->
                Row(Modifier.fillMaxWidth().clickable { nav.openProfile(u.id) }.padding(16.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FeedAvatar(u.id, 40.dp, u.avatarText, u.avatarVersion, u.avatarColor)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(u.username ?: "", style = feedStyle().copy(fontFamily = FeedFont.post, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 17.sp), maxLines = 1)
                        if (!u.bio.isNullOrEmpty()) Text(u.bio, style = feedStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    action?.invoke(u) { reload++ }
                }
            }
        } }
    }
}

/**
 * Who follows a person and whom they follow, like Threads: two tabs with their counts, a search box, and a Follow /
 * Following button on every row. [followersFirst] picks the tab that opens first.
 */
@Composable
fun FeedFollowListPage(userId: String, followersFirst: Boolean, store: FeedStore, nav: FeedNav) {
    val scope = rememberCoroutineScope()
    var showFollowers by remember { mutableStateOf(followersFirst) }
    var followers by remember { mutableStateOf<List<FeedUser>?>(null) }
    var following by remember { mutableStateOf<List<FeedUser>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    val followedHere = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    LaunchedEffect(reload) {
        failed = false
        val a = scope.async { store.followList(userId, true) }
        val b = scope.async { store.followList(userId, false) }
        a.await()?.let { followers = it }
        b.await()?.let { following = it }
        failed = followers == null && following == null
    }
    val list = if (showFollowers) followers else following
    val needle = query.trim().lowercase()
    val shown = list.orEmpty().filter { needle.isEmpty() || (it.username ?: "").lowercase().contains(needle) }
    val ink = MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth()) {
            for ((isFollowers, titleKey, count) in listOf(Triple(true, "followersTitle", followers?.size), Triple(false, "followingTitle", following?.size))) {
                val selected = showFollowers == isFollowers
                Column(Modifier.weight(1f).clickable { showFollowers = isFollowers }.padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ft(titleKey), style = feedStyle().copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = if (selected) ink else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(count?.toString() ?: " ", style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if (selected) ink else androidx.compose.ui.graphics.Color.Transparent))
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        when {
            failed -> Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(ft("failed"), style = feedStyle()); Spacer(Modifier.height(12.dp)); Button({ reload++ }) { Text(ft("retry"), style = feedStyle()) }
            }
            list == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            else -> FeedPullRefresh({ reload++; kotlinx.coroutines.delay(700) }) { LazyColumn(Modifier.fillMaxSize()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp).height(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Search, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f), Alignment.CenterStart) {
                            if (query.isEmpty()) Text(ft("searchPeople"), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            androidx.compose.foundation.text.BasicTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = feedStyle().copy(color = ink), cursorBrush = androidx.compose.ui.graphics.SolidColor(ink))
                        }
                        if (query.isNotEmpty()) Icon(Icons.Filled.Close, ft("searchClear"), Modifier.size(18.dp).clickable { query = "" }, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (shown.isEmpty()) item {
                    Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(if (query.isEmpty()) Icons.Outlined.Groups else Icons.Filled.Search, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.height(12.dp))
                        Text(ft(if (query.isNotEmpty()) "searchNothing" else if (showFollowers) "noFollowers" else "noFollowingYet"), style = feedStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(shown, key = { it.id }) { u ->
                    Row(Modifier.fillMaxWidth().clickable { nav.openProfile(u.id) }.padding(16.dp, 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        FeedAvatar(u.id, 44.dp, u.avatarText, u.avatarVersion, u.avatarColor)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(u.username ?: "", style = feedStyle().copy(fontFamily = FeedFont.post, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 17.sp), maxLines = 1)
                            if (!u.bio.isNullOrEmpty()) Text(u.bio, style = feedStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        if (FeedSession.isSignedIn && u.id != FeedSession.user?.id) {
                            val isFollowing = followedHere[u.id] ?: u.followedByMe ?: false
                            FeedFollowPill(isFollowing) {
                                followedHere[u.id] = !isFollowing  // shown at once; the server's answer settles it
                                scope.launch { followedHere[u.id] = store.setFollowing(!isFollowing, u.id)?.followedByMe ?: isFollowing }
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            } }
        }
    }
}

/** Report a post or a person: pick a reason, add words if you like, send; offers to block them too. A sheet, like iOS. */
@Composable
fun FeedReportDialog(post: FeedPost?, userId: String, store: FeedStore, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var alsoBlock by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onSurface
    val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ink.copy(alpha = 0.07f))
    FeedSheet(ft("report"), onClose = onDone) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(ft("reportWhy"), Modifier.padding(horizontal = 4.dp), style = feedStyle(MaterialTheme.typography.titleMedium).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            Column(card) {
                feedReportReasons.forEachIndexed { index, (code, key) ->
                    Row(Modifier.fillMaxWidth().clickable { reason = code }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ft(key), Modifier.weight(1f), style = feedStyle(MaterialTheme.typography.bodyLarge))
                        Icon(if (reason == code) Icons.Filled.CheckCircle else Icons.Outlined.Circle, null, tint = if (reason == code) ink else ink.copy(alpha = 0.35f))
                    }
                    if (index < feedReportReasons.lastIndex) HorizontalDivider(Modifier.padding(start = 16.dp), color = ink.copy(alpha = 0.1f))
                }
            }
            Box(card.padding(16.dp)) {
                if (note.isEmpty()) Text(ft("reportNote"), style = feedStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                androidx.compose.foundation.text.BasicTextField(
                    note, { note = it.take(300) }, Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FeedFont.post, fontSize = 17.sp, color = ink), cursorBrush = androidx.compose.ui.graphics.SolidColor(ink),
                )
            }
            Row(card.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(ft("reportAlsoBlock"), Modifier.weight(1f), style = feedStyle(MaterialTheme.typography.bodyLarge))
                Switch(alsoBlock, { alsoBlock = it })
            }
            if (failed) Text(ft("failed"), Modifier.padding(horizontal = 4.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error)
        }
        val canSend = reason != null && !sending
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).clip(androidx.compose.foundation.shape.CircleShape)
                .background(if (canSend) ink else ink.copy(alpha = 0.1f))
                .clickable(enabled = canSend) {
                    val chosen = reason ?: return@clickable
                    sending = true; failed = false
                    scope.launch {
                        val ok = if (post != null) store.report(post, chosen, note.trim()) else store.reportUser(userId, chosen, note.trim())
                        sending = false
                        if (!ok) { failed = true; return@launch }
                        if (alsoBlock) store.block(userId)
                        android.widget.Toast.makeText(context, FeedText.t(context, "reported"), android.widget.Toast.LENGTH_SHORT).show()
                        onDone()
                    }
                }.padding(vertical = 14.dp),
            Alignment.Center,
        ) { Text(ft("reportSend"), style = feedStyle(MaterialTheme.typography.titleSmall).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = if (canSend) MaterialTheme.colorScheme.background else ink.copy(alpha = 0.4f)) }
    }
}
