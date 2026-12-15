package com.shoktuk.shoktukkeyboard.keyboard

import android.graphics.PointF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import com.shoktuk.shoktukkeyboard.keyboard.core.GlideCore
import kotlin.math.hypot
import kotlin.math.max
import androidx.compose.ui.unit.dp

/** Where every letter key is on screen (window coordinates), kept by the keys themselves; glide typing reads it when a touch starts. */
object GlideKeys {
    private val centres = HashMap<String, Pair<String, PointF>>()

    fun put(id: String, text: String, x: Float, y: Float) {
        // Only letter keys take part: not the dot, the comma or any other symbol key.
        if (text.isNotEmpty() && text.codePointCount(0, text.length) == 1 && Character.isLetter(text.codePointAt(0))) centres[id] = text to PointF(x, y)
    }

    fun remove(id: String) { centres.remove(id) }

    /** The settings gear in the top bar (window pixels), for the debug store tool's ring; null when the bar does not show it. */
    @Volatile var gear: PointF? = null

    /** True while a key's hold popup is open: the finger is picking from it, so it is never a glide. */
    @Volatile var popupOpen = false

    /** Letter -> centre. */
    fun byText(): Map<String, PointF> = centres.values.associate { it.first to it.second }
}

/**
 * Glide typing for the Compose keyboard, the same gesture as the old GlideContainer: a touch that starts on a letter and
 * travels more than about a key and a half becomes a glide. The keys are cancelled (the events are consumed before they
 * reach them), a trail follows the finger, and on release the best matching word is typed.
 */
@Composable
fun Modifier.glideTyping(enabled: Boolean): Modifier {
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val trace = remember { ArrayList<Offset>() }
    var tick by remember { mutableIntStateOf(0) }
    var gliding by remember { mutableStateOf(false) }
    val trail = Color(0x8C007AFF)

    return this
        .onGloballyPositioned { origin = it.positionInWindow() }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val start = down.position + origin
                val centres = GlideKeys.byText()
                val kw = GlideCore.keyWidthOf(centres.values, size.width.toFloat())
                if (centres.values.none { hypot(it.x - start.x, it.y - start.y) < kw * 0.9f }) return@awaitEachGesture
                trace.clear(); trace.add(start)
                val minimum = max(kw * 1.5f, density.density * 56f)
                var glide = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    // A second finger means ordinary two-thumb typing, never a glide.
                    if (!glide && event.changes.size > 1) break
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    val p = change.position + origin
                    if (change.changedToUp()) {
                        if (glide) {
                            change.consume()
                            trace.add(p)
                            val points = trace.map { PointF(it.x, it.y) }
                            val host = KeyboardViewControllerBase.context
                            GlideCore.finish(host, points, GlideKeys.byText(), size.width.toFloat()) { host.refreshAutoCaps() }
                        }
                        break
                    }
                    trace.add(p)
                    if (!glide && !GlideKeys.popupOpen && hypot(p.x - start.x, p.y - start.y) > minimum) { glide = true; gliding = true }
                    if (glide) { change.consume(); tick++ }
                }
                gliding = false
                tick++
            }
        }
        .drawWithContent {
            drawContent()
            tick.hashCode()
            if (gliding && trace.size > 1) {
                val path = Path()
                path.moveTo(trace[0].x - origin.x, trace[0].y - origin.y)
                for (i in 1 until trace.size) path.lineTo(trace[i].x - origin.x, trace[i].y - origin.y)
                drawPath(path, trail, style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
}
