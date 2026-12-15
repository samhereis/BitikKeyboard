package com.shoktuk.shoktukkeyboard.keyboard

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * How a letter key tells its kind besides its text (the key's button type for that page decides; same as on iOS):
 * - Bitik vowel (type 4): just the colored fill, nothing else.
 * - Bitik special letter (type 5): standard fill and shape, connected outline in the vowel (4) and consonant (5) colors
 *   alternating, or in one of them for the letters in [ORANGE_ONLY_SPECIALS].
 * - Any other alphabet, a letter that differs from the standard layout: standard fill, connected outline,
 *   indigo = vowel (type 4), orange = consonant (type 5).
 */
sealed class KeyMark {
    object None : KeyMark()
    class Dashed(val colors: IntArray) : KeyMark()

    /** Bitik and the alphabets' new letters keep the standard key color; the dashes carry the color. */
    val keepsStandardFill: Boolean get() = this is Dashed

    companion object {
        /** Bitik special letters (by the transcription under them, "Č" written "Ç") that only get the consonant (5) dashes. */
        val ORANGE_ONLY_SPECIALS = setOf("RT", "NÇ", "LT", "NT")

        /**
         * The theme colour for a thin outline: fully opaque, and lifted (dark mode) or deepened (light mode), because the
         * wallpaper-derived palette is muted and a 1 dp line of it reads dim on the dark keyboard. The hue still follows the phone's theme.
         */
        fun vivid(color: Int): Int {
            val opaque = color or 0xFF000000.toInt()
            val night = (com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardRuntime.context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(opaque, hsv)
            hsv[1] = max(hsv[1], 0.6f)
            // Dark mode: lift to a bright tone. Light mode: pull down to a deep tone, so the line stands out on the pale key.
            hsv[2] = if (night) max(hsv[2], 0.95f) else min(hsv[2], 0.55f)
            return android.graphics.Color.HSVToColor(hsv)
        }

        fun resolve(key: KeyEntry, isCaps: Boolean): KeyMark {
            val type = (if (isCaps) key.buttonType_uppercase else key.buttonType_lowerCase) ?: 1
            if (type != 4 && type != 5) return None
            val vowel = vivid(KeyboardTheme.getColorInt(4))
            val consonant = vivid(KeyboardTheme.getColorInt(5))
            if (MyKeyboardService.current_writingSystem == WritingSystem.Bitik) {
                if (type == 4) return None
                val hint = ((if (isCaps) key.upperCaseRomanization else key.lowerCaseRomanization) ?: "").uppercase().replace("Č", "Ç")
                return Dashed(if (hint in ORANGE_ONLY_SPECIALS) intArrayOf(consonant) else intArrayOf(vowel, consonant))
            }
            return Dashed(intArrayOf(if (type == 4) vowel else consonant))
        }
    }
}

/** Draws a key: its fill and the connected outline. */
class KeyMarkDrawable(
    private val mark: KeyMark,
    private val fillColor: Int,
    private val cornerRadiusPx: Float,
    private val density: Float
) : Drawable() {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = fillColor }
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = DASH_WIDTH_DP * density }

    /** Rounded rectangle with a different radius per corner (top-left, top-right, bottom-right, bottom-left), inset by `inset` px. */
    private fun shape(bounds: RectF, radii: FloatArray, inset: Float): Path {
        val r = RectF(bounds.left + inset, bounds.top + inset, bounds.right - inset, bounds.bottom - inset)
        val adjusted = FloatArray(8) { max(0f, radii[it / 2] - inset) }
        return Path().apply { addRoundRect(r, adjusted, Path.Direction.CW) }
    }

    override fun draw(canvas: Canvas) {
        val b = RectF(bounds)
        val radii = FloatArray(4) { cornerRadiusPx }
        canvas.drawPath(shape(b, radii, 0f), fillPaint)
        val colors = when (mark) {
            is KeyMark.Dashed -> mark.colors
            else -> return
        }
        val outline = shape(b, radii, dashPaint.strokeWidth / 2)
        val length = PathMeasure(outline, true).length
        // A whole number of dash+gap cycles fits the outline, so every gap is as long as a dash, also where it closes.
        val dash0 = DASH_DP * density
        val gap0 = GAP_DP * density
        val period0 = colors.size * (dash0 + gap0)
        val scale = if (length > 0f) length / max(1, (length / period0).roundToInt()) / period0 else 1f
        val dash = dash0 * scale
        val gap = gap0 * scale
        val period = colors.size * (dash + gap)
        colors.forEachIndexed { index, color ->
            dashPaint.color = color
            val phase = (period - index * (dash + gap)) % period
            dashPaint.pathEffect = if (colors.size == 1) null else DashPathEffect(floatArrayOf(dash, period - dash), phase)
            canvas.drawPath(outline, dashPaint)
        }
    }

    override fun setAlpha(alpha: Int) { fillPaint.alpha = alpha; dashPaint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { fillPaint.colorFilter = colorFilter; dashPaint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        // The outline: thin and connected, right on the edge. With two colors they alternate in segments with no gaps between.
        const val DASH_WIDTH_DP = 1f
        const val DASH_DP = 10f
        const val GAP_DP = 0f
    }
}
