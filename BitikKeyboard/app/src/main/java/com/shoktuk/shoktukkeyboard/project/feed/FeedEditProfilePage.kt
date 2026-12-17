package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
    val hasPicture = me.avatarText != null || me.avatarVersion != null
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            busy = true; error = null
            scope.launch {
                try {
                    val jpeg = FeedImageTools.squareAvatar(context, uri) ?: throw FeedApiError.Rejected("bad_image")
                    store.uploadAvatar(jpeg)
                    symbols = ""
                } catch (e: Exception) { error = FeedText.message(context, e) }
                busy = false
            }
        }
    }

    var picture by remember { mutableStateOf(false) }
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

    if (picture) FeedSheet(ft("profilePicture"), onClose = { picture = false; lettersOpen = false }, trailing = {
        FeedCircleButton("Done", { picture = false; lettersOpen = false }) { Icon(Icons.Filled.Check, null, Modifier.size(22.dp)) }
    }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Box(Modifier.padding(top = 20.dp)) { FeedAvatar(me.id, 140.dp, symbols.ifEmpty { null }, if (symbols.isEmpty()) me.avatarVersion else null, color) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                @Composable
                fun Option(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit) {
                    Column(Modifier.width(96.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(58.dp).clip(CircleShape).background(ink.copy(alpha = 0.1f)), Alignment.Center) { Icon(icon, null, tint = tint) }
                        Text(label, Modifier.padding(top = 8.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = if (tint == ink) MaterialTheme.colorScheme.onSurfaceVariant else tint, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                Option(ft("avatarLetters"), Icons.Filled.TextFields, ink) { lettersOpen = !lettersOpen }
                Option(ft("choosePhoto"), Icons.Outlined.Image, ink) { if (!busy) pickPhoto() }
                if (hasPicture) Option(ft("removePicture"), Icons.Outlined.Delete, MaterialTheme.colorScheme.error) { if (!busy) removePhoto() }
            }
            if (lettersOpen) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ink.copy(alpha = 0.06f)).padding(14.dp)) {
                    Box {
                        if (symbols.isEmpty()) Text(ft("symbolsPlaceholder"), style = feedStyle(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                        BasicTextField(
                            symbols, { symbols = it.codePoints().toArray().take(2).joinToString("") { cp -> String(Character.toChars(cp)) } }, Modifier.fillMaxWidth(),
                            singleLine = true, textStyle = fieldStyle, cursorBrush = SolidColor(ink),
                        )
                    }
                }
                Text(ft("symbolsHint"), Modifier.padding(horizontal = 4.dp), style = feedStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeedTheme.palette.forEachIndexed { index, c ->
                        val selected = (color ?: FeedTheme.stableHash(me.id).rem(6).toInt()) == index
                        Box(Modifier.size(34.dp).clip(CircleShape).background(c).border(if (selected) 3.dp else 0.dp, ink, CircleShape).clickable { color = index })
                    }
                }
            }
        }
    }
}
