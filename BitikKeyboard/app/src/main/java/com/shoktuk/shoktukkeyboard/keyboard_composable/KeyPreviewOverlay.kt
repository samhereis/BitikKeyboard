package com.shoktuk.shoktukkeyboard.keyboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/**
 * The enlarged copy of the key under the finger. One for the whole keyboard: the key being pressed publishes where it sits and what to draw,
 * [KeyPreviewOverlay] draws it above the keys. It used to be a Popup per key, a window made, laid out and removed on every press, which
 * took most of the time of a keystroke (a phone drew 77% of its frames late while typing fast) and made fast typing skip keys.
 */
internal object KeyPreviewHost {
    class Preview(val owner: Any, val left: Float, val top: Float, val content: @Composable () -> Unit)

    var current by mutableStateOf<Preview?>(null)
        private set

    /** [left] and [top] are window pixels. */
    fun show(owner: Any, left: Float, top: Float, content: @Composable () -> Unit) {
        current = Preview(owner, left, top, content)
    }

    /** Takes the preview away, but only when [owner] is the key that put it there (another key may already have taken over). */
    fun hide(owner: Any) {
        if (current?.owner === owner) current = null
    }
}

/** Draws the shared key preview; [origin] is where the overlay's parent starts in the window, so the preview lands where the old Popup did. */
@Composable
internal fun KeyPreviewOverlay(origin: Offset) {
    val p = KeyPreviewHost.current ?: return
    Box(Modifier.offset { IntOffset((p.left - origin.x).roundToInt(), (p.top - origin.y).roundToInt()) }) { p.content() }
}
