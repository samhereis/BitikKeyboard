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
