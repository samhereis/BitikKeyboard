package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** What the app's top bar shows while the Feed is open: a page title and a back button once a page is opened over the tabs (like iOS). */
object FeedChrome {
    var title by mutableStateOf<String?>(null)
    var canGoBack by mutableStateOf(false)
    var goBack: () -> Unit = {}
}

/** The round, softly filled button used in the headers (menu, settings, back, close, done), like iOS. */
@Composable
fun FeedCircleButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    Box(
        modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.1f else 0.05f))
            .semantics { contentDescription = label }.clickable(enabled = enabled, onClick = onClick),
        Alignment.Center,
    ) { content() }
}

/** A sheet that slides up over the Feed: a round close button, a centred title and (optionally) a button on the right. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedSheet(title: String, onClose: () -> Unit, trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        androidx.compose.foundation.layout.Column(Modifier.fillMaxHeight(0.94f)) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), Alignment.Center) {
                FeedCircleButton("Close", onClose, Modifier.align(Alignment.CenterStart)) { Icon(Icons.Filled.Close, null, Modifier.size(22.dp)) }
                Text(title, style = feedStyle(MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.SemiBold))
                if (trailing != null) Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
            }
            content()
        }
    }
}

/** One row of a [FeedMenuSheet]. */
class FeedMenuItem(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val destructive: Boolean = false, val action: () -> Unit)

/** The post's `…` menu as a bottom sheet, like iOS and Threads: rows in rounded groups, the title on the left and its icon on the right, delete / report / block in red in a group of their own. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedMenuSheet(groups: List<List<FeedMenuItem>>, onClose: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        androidx.compose.foundation.layout.Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
            groups.filter { it.isNotEmpty() }.forEach { items ->
                androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ink.copy(alpha = 0.07f))) {
                    items.forEachIndexed { index, item ->
                        val tint = if (item.destructive) MaterialTheme.colorScheme.error else ink
                        androidx.compose.foundation.layout.Row(
                            Modifier.fillMaxWidth().clickable { onClose(); item.action() }.padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.title, Modifier.weight(1f), style = feedStyle(MaterialTheme.typography.bodyLarge).copy(fontWeight = FontWeight.SemiBold), color = tint)
                            Icon(item.icon, null, Modifier.size(22.dp), tint = tint)
                        }
                        if (index < items.lastIndex) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 16.dp), color = ink.copy(alpha = 0.1f))
                    }
                }
            }
        }
    }
}
