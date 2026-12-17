package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.BasicTextField

/** Change your username, bio, and your picture (one or two symbols on a colour). */
@Composable
fun FeedEditProfilePage(store: FeedStore, nav: FeedNav) {
    val me = FeedSession.user ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf(me.username ?: "") }
    var bio by remember { mutableStateOf(me.bio ?: "") }
    var symbols by remember { mutableStateOf(me.avatarText ?: "") }
    var color by remember { mutableStateOf(me.avatarColor) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val badBio = FeedScript.disallowed(bio)
    var picture by remember { mutableStateOf(false) }
    val hasPicture = me.avatarText != null || me.avatarVersion != null
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            busy = true; error = null
            scope.launch {
                try {
                    val jpeg = FeedImageTools.squareAvatar(context, uri) ?: throw FeedApiError.Rejected("bad_image")
                    store.uploadAvatar(jpeg)
                    symbols = ""; picture = false
                } catch (e: Exception) { error = FeedText.message(context, e) }
                busy = false
            }
        }
    }

    var lettersOpen by remember { mutableStateOf(false) }
    val ink = MaterialTheme.colorScheme.onSurface
    val valid = !busy && FeedUsername.isValid(username) && badBio.isEmpty()
    fun save() {
        busy = true; error = null
        scope.launch {
            try {
                val fields = mutableMapOf<String, Any?>("bio" to bio.trim(), "avatarText" to symbols.trim(), "avatarColor" to color)
                // Only a changed name is sent: it can't be changed again for 10 days.
                if (!username.equals(me.username, ignoreCase = false)) fields["username"] = username
                store.updateMe(fields)
                nav.back()
            } catch (e: Exception) { error = FeedText.message(context, e) }
            busy = false
        }
    }
    val pickPhoto = { photoPicker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val removePhoto = {
        busy = true; error = null
        scope.launch {
            try { store.removeAvatar(); symbols = ""; color = null } catch (e: Exception) { error = FeedText.message(context, e) }
            busy = false
        }
        Unit
    }
    val fieldStyle = TextStyle(fontFamily = FeedFont.post, fontSize = 17.sp, color = ink)

    FeedSheet(ft("editProfile"), onClose = nav.back, trailing = {
        FeedCircleButton("Save", { save() }, enabled = valid) { Icon(Icons.Filled.Check, null, Modifier.size(22.dp)) }
    }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(ink.copy(alpha = 0.06f)).border(1.dp, ink.copy(alpha = 0.12f), RoundedCornerShape(24.dp)).padding(16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(ft("username"), style = feedStyle(MaterialTheme.typography.titleSmall).copy(fontWeight = FontWeight.SemiBold))
                        Row(Modifier.padding(top = 4.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("@", style = fieldStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            BasicTextField(username, { username = FeedUsername.sanitize(it) }, Modifier.fillMaxWidth(), singleLine = true, textStyle = fieldStyle, cursorBrush = SolidColor(ink))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.clickable { picture = true }) { FeedAvatar(me.id, 56.dp, symbols.ifEmpty { null }, if (symbols.isEmpty()) me.avatarVersion else null, color) }
                }
                androidx.compose.material3.HorizontalDivider(color = ink.copy(alpha = 0.12f))
                Text(ft("bio"), Modifier.padding(top = 12.dp), style = feedStyle(MaterialTheme.typography.titleSmall).copy(fontWeight = FontWeight.SemiBold))
                Box(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    if (bio.isEmpty()) Text(ft("bioPlaceholder"), style = feedStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    BasicTextField(bio, { bio = it.take(FeedConfig.maxBioLength) }, Modifier.fillMaxWidth().heightIn(min = 120.dp), textStyle = fieldStyle, cursorBrush = SolidColor(ink))
                }
                Text("${bio.length}/${FeedConfig.maxBioLength}", Modifier.align(Alignment.End), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val hint = listOf(ft("nameHint"), ft("nameOnce"), ft("rule").trim()).joinToString("\n")
            Text(hint, Modifier.padding(horizontal = 6.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (badBio.isNotEmpty()) Text(ft("notAllowed", badBio.joinToString(" ")), Modifier.padding(horizontal = 6.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error)
            error?.let { Text(it, Modifier.padding(horizontal = 6.dp), style = feedStyle(), color = MaterialTheme.colorScheme.error) }
        }
    }

    // The picture studio, like iOS: the big circle is the text field in Letters mode, 12 colours below, ✓ saves at once.
    var sSymbols by remember(picture) { mutableStateOf(symbols) }
    var sColor by remember(picture) { mutableStateOf(color) }
    var lettersMode by remember(picture) { mutableStateOf(me.avatarVersion == null) }
    val sBad = FeedScript.disallowed(sSymbols)
    val sChanged = sSymbols != (me.avatarText ?: "") || sColor != me.avatarColor
    val canSaveLetters = lettersMode && sBad.isEmpty() && sChanged && !busy
    if (picture) FeedSheet(ft("profilePicture"), onClose = { picture = false }, trailing = {
        FeedCircleButton(ft("save"), {
            busy = true; error = null
            scope.launch {
                try {
                    store.updateMe(mapOf("avatarText" to sSymbols.trim(), "avatarColor" to sColor))
                    symbols = sSymbols; color = sColor; picture = false
                } catch (e: Exception) { error = FeedText.message(context, e) }
                busy = false
            }
        }, enabled = canSaveLetters) { Icon(Icons.Filled.Check, null, Modifier.size(22.dp)) }
    }) {
        val focus = remember { androidx.compose.ui.focus.FocusRequester() }
        var typing by remember { mutableStateOf(false) }
        androidx.compose.runtime.LaunchedEffect(Unit) { if (lettersMode) runCatching { focus.requestFocus() } }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp)) {
            val big = 156.dp
            Box(Modifier.padding(top = 14.dp)) {
                if (lettersMode) {
                    val two = sSymbols.codePointCount(0, sSymbols.length) >= 2
                    val size = (big.value * if (two) 0.38f else 0.5f).sp
                    Box(
                        Modifier.size(big).clip(CircleShape).background(FeedTheme.sealColor(me.id, sColor))
                            .border(if (typing) 2.dp else 0.dp, ink.copy(alpha = 0.35f), CircleShape)
                            .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { focus.requestFocus() },
                        Alignment.Center,
                    ) {
                        if (sSymbols.isEmpty()) Text(FeedTheme.sealGlyph(me.id), color = Color.White.copy(alpha = 0.35f), fontFamily = FeedFont.post, fontSize = size)
                        BasicTextField(
                            sSymbols,
                            { new -> sSymbols = new.filter { !it.isWhitespace() }.codePoints().toArray().take(2).joinToString("") { cp -> String(Character.toChars(cp)) }; error = null },
                            Modifier.padding(horizontal = big * 0.08f).focusRequester(focus).onFocusChanged { typing = it.isFocused },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = FeedFont.post, fontSize = size, color = Color.White, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                            cursorBrush = SolidColor(Color.White),
                        )
                    }
                } else {
                    FeedAvatar(me.id, big, me.avatarText, me.avatarVersion, me.avatarColor)
                }
            }
            Text(ft("avatarTypeHint"), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (lettersMode) 1f else 0f))
            error?.let { Text(it, style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error) }
            if (sBad.isNotEmpty()) Text(ft("notAllowed", sBad.take(8).joinToString(" ")), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.error)
            if (lettersMode) {
                val current = sColor ?: FeedTheme.stableHash(me.id).rem(6).toInt()
                Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    FeedTheme.palette.withIndex().toList().chunked(6).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { (index, c) ->
                                Box(Modifier.size(46.dp).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { sColor = index }, Alignment.Center) {
                                    Box(Modifier.size(38.dp).clip(CircleShape).background(c))
                                    if (current == index) Box(Modifier.size(46.dp).border(2.dp, ink, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                @Composable
                fun Option(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, highlighted: Boolean = false, onClick: () -> Unit) {
                    Column(Modifier.width(84.dp).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(56.dp).clip(CircleShape).background(ink.copy(alpha = if (highlighted) 0.14f else 0.07f)), Alignment.Center) { Icon(icon, null, tint = tint) }
                        Text(label, Modifier.padding(top = 8.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = if (tint == ink) MaterialTheme.colorScheme.onSurfaceVariant else tint, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2)
                    }
                }
                Option(ft("avatarLetters"), Icons.Filled.TextFields, ink, lettersMode) { lettersMode = true; runCatching { focus.requestFocus() } }
                Option(ft("choosePhoto"), Icons.Outlined.Image, ink, !lettersMode) { if (!busy) pickPhoto() }
                if (hasPicture) Option(ft("removePicture"), Icons.Outlined.Delete, MaterialTheme.colorScheme.error) { if (!busy) { removePhoto(); picture = false } }
            }
        }
    }
}
