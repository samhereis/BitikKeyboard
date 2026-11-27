package com.shoktuk.shoktukkeyboard.emoji

import Haptics
import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The hold-and-slide skin tone picker, the same gesture as iOS's: a tap types the emoji, holding it opens a strip of its tones
 * above it, sliding the finger over a tone highlights it, and lifting the finger on it picks it. Lifting anywhere else, or
 * sliding away and back out, picks nothing. Emoji with no tones are plain buttons.
 */
object EmojiTonePicker {
    private const val HOLD_MS = 350L
    private const val PER_ROW = 6

    @SuppressLint("ClickableViewAccessibility")
    fun attach(cell: TextView, variants: List<String>, onTap: () -> Unit, onPick: (String) -> Unit) {
        if (variants.size < 2) {
            cell.setOnClickListener { Haptics.perform(it, HapticFeedbackConstants.KEYBOARD_TAP); onTap() }
            return
        }
        val handler = Handler(Looper.getMainLooper())
        val slop = ViewConfiguration.get(cell.context).scaledTouchSlop
        var strip: Strip? = null
        var downX = 0f
        var downY = 0f
        var moved = false
        val openStrip = Runnable {
            if (moved) return@Runnable
            cell.parent?.requestDisallowInterceptTouchEvent(true)
            Haptics.perform(cell, HapticFeedbackConstants.LONG_PRESS)
            strip = Strip(cell, variants).also { it.show() }
        }

        cell.setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX; downY = ev.rawY; moved = false
                    handler.postDelayed(openStrip, HOLD_MS)
                }
                MotionEvent.ACTION_MOVE -> {
                    val held = strip
                    if (held != null) held.highlightAt(ev.rawX, ev.rawY)
                    else if (abs(ev.rawX - downX) > slop || abs(ev.rawY - downY) > slop) { moved = true; handler.removeCallbacks(openStrip) }
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(openStrip)
                    val shown = strip
                    strip = null
                    if (shown != null) {
                        val picked = shown.pickedAt(ev.rawX, ev.rawY)
                        shown.dismiss()
                        if (picked != null) onPick(picked)
                    } else if (!moved) {
                        Haptics.perform(v, HapticFeedbackConstants.KEYBOARD_TAP)
                        onTap()
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(openStrip)
                    strip?.dismiss()
                    strip = null
                }
            }
            true
        }
    }

    /**
     * The strip of tones: rows of [PER_ROW], drawn in the keyboard's own overlay above the held emoji (so it needs no window of its
     * own), kept inside the keyboard, and highlighted by where the finger is on screen.
     */
    private class Strip(private val anchor: View, private val variants: List<String>) {
        private val context = anchor.context
        private val density = context.resources.displayMetrics.density
        private val cellPx = max(anchor.width, (44 * density).toInt())
        private val padding = (6 * density).toInt()
        private val cells = ArrayList<TextView>()
        private var highlighted = -1
        private val root = anchor.rootView as ViewGroup
        private val content: LinearLayout
        private var screenLeft = 0
        private var screenTop = 0

        init {
            content = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(padding, padding, padding, padding)
                background = GradientDrawable().apply {
                    cornerRadius = 14 * density
                    setColor(KeyboardTheme.getColor(0).toColorInt())
                    setStroke(max(1, density.toInt()), KeyboardTheme.getColor(5).toColorInt())
                }
                elevation = 8 * density
            }
            variants.chunked(PER_ROW).forEach { rowItems ->
                val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                rowItems.forEach { variant ->
                    val cell = TextView(context).apply {
                        text = variant
                        gravity = Gravity.CENTER
                        setTextSize(TypedValue.COMPLEX_UNIT_PX, cellPx * 0.55f)
                        layoutParams = LinearLayout.LayoutParams(cellPx, cellPx)
                    }
                    cells.add(cell)
                    row.addView(cell)
                }
                content.addView(row)
            }
        }

        fun show() {
            val width = padding * 2 + min(variants.size, PER_ROW) * cellPx
            val height = padding * 2 + ((variants.size + PER_ROW - 1) / PER_ROW) * cellPx
            content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            val inRoot = IntArray(2)
            val rootOnScreen = IntArray(2)
            anchor.getLocationInWindow(inRoot)
            root.getLocationOnScreen(rootOnScreen)
            val x = min(max(0, inRoot[0] + anchor.width / 2 - width / 2), max(0, root.width - width))
            val y = max(0, inRoot[1] - height - (4 * density).toInt())
            content.layout(x, y, x + width, y + height)
            screenLeft = rootOnScreen[0] + x
            screenTop = rootOnScreen[1] + y
            root.overlay.add(content)
        }

        /** Which tone is under the finger, from where the strip sits on screen. */
        private fun indexAt(rawX: Float, rawY: Float): Int {
            val col = ((rawX - screenLeft - padding) / cellPx).toInt()
            val row = ((rawY - screenTop - padding) / cellPx).toInt()
            if (rawX < screenLeft + padding || rawY < screenTop + padding || col !in 0 until PER_ROW || row < 0) return -1
            return (row * PER_ROW + col).takeIf { it < variants.size } ?: -1
        }

        fun highlightAt(rawX: Float, rawY: Float) {
            val index = indexAt(rawX, rawY)
            if (index == highlighted) return
            highlighted = index
            if (index >= 0) Haptics.perform(anchor, HapticFeedbackConstants.KEYBOARD_TAP)
            cells.forEachIndexed { i, cell ->
                cell.background = if (i == index) GradientDrawable().apply { cornerRadius = 10 * density; setColor(Color.parseColor("#33007AFF")) } else null
            }
        }

        fun pickedAt(rawX: Float, rawY: Float): String? = indexAt(rawX, rawY).takeIf { it >= 0 }?.let { variants[it] }

        fun dismiss() = root.overlay.remove(content)
    }
}
