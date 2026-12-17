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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            FeedAvatar(me.id, 88.dp, symbols.ifEmpty { null }, if (symbols.isEmpty()) me.avatarVersion else null, color)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            androidx.compose.material3.OutlinedButton(enabled = !busy, onClick = { photoPicker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text(ft("choosePhoto"), style = feedStyle()) }
            if (hasPicture) androidx.compose.material3.OutlinedButton(enabled = !busy, onClick = {
                busy = true; error = null
                scope.launch {
                    try { store.removeAvatar(); symbols = ""; color = null } catch (e: Exception) { error = FeedText.message(context, e) }
                    busy = false
                }
            }) { Text(ft("removePicture"), style = feedStyle()) }
        }
        Text(ft("avatarLetters"), style = feedStyle(MaterialTheme.typography.titleSmall))
        OutlinedTextField(
            symbols, { symbols = it.codePoints().toArray().take(2).joinToString("") { cp -> String(Character.toChars(cp)) } }, Modifier.fillMaxWidth(), singleLine = true,
            textStyle = TextStyle(fontFamily = FeedFont.post, color = MaterialTheme.colorScheme.onSurface),
            placeholder = { Text(ft("symbolsPlaceholder"), style = feedStyle()) },
            supportingText = { Text(ft("symbolsHint"), style = feedStyle(MaterialTheme.typography.bodySmall)) },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FeedTheme.palette.forEachIndexed { index, c ->
                val selected = (color ?: FeedTheme.stableHash(me.id).rem(6).toInt()) == index
                androidx.compose.foundation.layout.Box(Modifier.size(34.dp).clip(CircleShape).background(c).border(if (selected) 3.dp else 0.dp, Color.White, CircleShape).clickable { color = index })
            }
        }
        Text(ft("username"), style = feedStyle(MaterialTheme.typography.titleSmall))
        OutlinedTextField(username, { username = FeedUsername.sanitize(it) }, Modifier.fillMaxWidth(), singleLine = true, prefix = { Text("@") },
            supportingText = { Text(ft("nameHint") + "\n" + ft("nameOnce"), style = feedStyle(MaterialTheme.typography.bodySmall)) })
        Text(ft("bio"), style = feedStyle(MaterialTheme.typography.titleSmall))
        OutlinedTextField(bio, { bio = it.take(FeedConfig.maxBioLength) }, Modifier.fillMaxWidth(), minLines = 3,
            textStyle = TextStyle(fontFamily = FeedFont.post, color = MaterialTheme.colorScheme.onSurface),
            placeholder = { Text(ft("bioPlaceholder"), style = feedStyle()) },
            supportingText = { Text(if (badBio.isNotEmpty()) ft("notAllowed", badBio.joinToString(" ")) else "${bio.length}/${FeedConfig.maxBioLength}", style = feedStyle(MaterialTheme.typography.bodySmall)) })
        error?.let { Text(it, style = feedStyle(), color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(4.dp))
        Button(enabled = !busy && FeedUsername.isValid(username) && badBio.isEmpty(), onClick = {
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
        }, modifier = Modifier.fillMaxWidth()) { Text(ft("save"), style = feedStyle()) }
    }
}
