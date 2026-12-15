package com.shoktuk.shoktukkeyboard.keyboard

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import com.shoktuk.shoktukkeyboard.project.data.ResizeSync
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bottomOffset
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardHeight

/** The picture of the label-less keyboard that the resize screen stretches while the edges are dragged. */
object ResizeSnapshot {
    var bitmap: android.graphics.Bitmap? = null

    /** Hides every label for two frames, draws the keyboard (without the space under it) into [bitmap], then calls [done]. */
    fun capture(view: android.view.View, bottomPaddingPx: Int, done: () -> Unit) {
        val width = view.width
        val height = view.height - bottomPaddingPx
        if (width <= 0 || height <= 0) { bitmap = null; done(); return }
        CursorDrag.snapshot = true
        val choreographer = android.view.Choreographer.getInstance()
        choreographer.postFrameCallback {
            choreographer.postFrameCallback {
                bitmap = runCatching {
                    android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
                }.getOrNull()
                CursorDrag.snapshot = false
                done()
            }
        }
    }
}

/**
 * The resize mode of the Compose keyboard. It hosts the same [ResizeOverlayView] the old keyboard uses, so the handles,
 * the snapping to the standard size and the limits are identical. The overlay draws plain keys (no captured picture of the
 * keyboard), and the keys of the real keyboard follow the new height as soon as the finger is lifted.
 */
@Composable
fun ResizeModeView(onDone: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var windowPx by remember { mutableIntStateOf(0) }

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(with(density) { windowPx.toDp() }),
        factory = { ctx ->
            // The space under the keyboard without the offset (the navigation bar).
            val base = (KeyboardViewControllerBase.bottomPaddingState.value - ctx.bottomOffset).coerceAtLeast(0)
            lateinit var overlay: ResizeOverlayView
            overlay = ResizeOverlayView(
                ctx,
                startHeight = ctx.keyboardHeight,
                startOffset = ctx.bottomOffset,
                defaultHeight = SettingsManager.DEFAULT_KEYBOARD_HEIGHT,
                defaultOffset = SettingsManager.DEFAULT_BOTTOM_OFFSET,
                basePadding = base,
                onChange = { keyHeight, offset ->
                    ctx.keyboardHeight = keyHeight
                    ctx.bottomOffset = offset
                    ResizeSync.tick++  // the sliders in the app follow along
                    windowPx = overlay.windowHeight()
                },
                onReleased = { },
                onDone = {
                    KeyboardViewControllerBase.refreshKeyHeight()
                    KeyboardViewControllerBase.context.recomputeBottomPadding()
                    onDone()
                })
            windowPx = overlay.windowHeight()
            overlay.setLook(ResizeSnapshot.bitmap)
            overlay
        })
}
