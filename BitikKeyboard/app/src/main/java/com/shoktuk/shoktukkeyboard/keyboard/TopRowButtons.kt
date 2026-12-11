package com.shoktuk.shoktukkeyboard.keyboard

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.inputmethodservice.InputMethodService
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.toColorInt
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme

/**
 * The one builder for every button of the top row (language switch, ★, emoji, resize, settings):
 * the same size, the same tint and the same optical centring whether the glyph is text or an icon, and no key background.
 */
object TopRowButtons {
    private fun container(service: InputMethodService, buttonHeight: Int, onClick: (() -> Unit)?) = FrameLayout(service).apply {
        isClickable = true
        isFocusable = true
        layoutParams = LinearLayout.LayoutParams(KeyboardTheme.getSystemButtonWidth(service), buttonHeight)
        setOnClickListener { onClick?.invoke() }
    }

    private fun glyphSize(buttonHeight: Int) = (buttonHeight / 2.5f)
    private fun tint(service: InputMethodService) = KeyboardTheme.getSystemButtonStyle(service).textColor.toColorInt()

    /** A text or emoji glyph, centred on its ink (not on its font metrics), so letters and emoji sit on the same line as the icons. */
    fun text(service: InputMethodService, text: String, buttonHeight: Int, onClick: (() -> Unit)? = null, applyBitikFont: Boolean = false): View =
        container(service, buttonHeight, onClick).apply {
            addView(GlyphView(service, text, glyphSize(buttonHeight), tint(service), KeyboardTheme.typefaceFor(service, text, Typeface.DEFAULT) ?: Typeface.DEFAULT), FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }

    fun drawable(service: InputMethodService, @DrawableRes drawableRes: Int, buttonHeight: Int, onClick: (() -> Unit)? = null): View =
        icon(service, ContextCompat.getDrawable(service, drawableRes), buttonHeight, onClick)

    fun asset(service: InputMethodService, assetPath: String, buttonHeight: Int, onClick: (() -> Unit)? = null): View =
        icon(service, KeyboardTheme.loadAssetDrawable(service, assetPath), buttonHeight, onClick)

    private fun icon(service: InputMethodService, drawable: android.graphics.drawable.Drawable?, buttonHeight: Int, onClick: (() -> Unit)?): View =
        container(service, buttonHeight, onClick).apply {
            drawable?.let { d ->
                val wrapped = DrawableCompat.wrap(d).mutate()
                DrawableCompat.setTint(wrapped, tint(service))
                val size = glyphSize(buttonHeight).toInt()
                addView(ImageView(service).apply { setImageDrawable(wrapped) },
                    FrameLayout.LayoutParams(size, size, android.view.Gravity.CENTER))
            }
        }

    /**
     * Auto Bitik, one tap from the top row: a plain icon while it is off, the same rotating rainbow ring the Bitik suggestion gets
     * while it is on. Follows the setting whoever changes it (this button or the settings panel).
     */
    fun autoBitik(service: InputMethodService, buttonHeight: Int): View {
        val glow = NewGlowDrawable().apply {
            cornerRadius = 100f  // a circle on a square view
            innerGlowWidth = 4f
            innerGlowBlur = 14
            refreshFilters()
        }
        val button = container(service, buttonHeight, null)
        val ringSize = (glyphSize(buttonHeight) * 1.7f).toInt()
        button.addView(View(service).apply { background = glow }, FrameLayout.LayoutParams(ringSize, ringSize, android.view.Gravity.CENTER))
        val tinted = DrawableCompat.wrap(ContextCompat.getDrawable(service, com.shoktuk.shoktukkeyboard.R.drawable.ic_key_auto_bitik)!!).mutate()
        DrawableCompat.setTint(tinted, tint(service))
        val iconSize = glyphSize(buttonHeight).toInt()
        button.addView(ImageView(service).apply { setImageDrawable(tinted) }, FrameLayout.LayoutParams(iconSize, iconSize, android.view.Gravity.CENTER))

        fun sync(animate: Boolean) {
            if (MyKeyboardService.isAutoBitik) {
                glow.startRotating()
                if (animate) glow.animateAlpha(1f, 400L, null) else glow.setVisibleAlpha(1f)
            } else if (animate) glow.animateAlpha(0f, 400L) { glow.stopRotating() } else { glow.setVisibleAlpha(0f); glow.stopRotating() }
        }
        sync(false)
        onBitikModeChanged.addListener { button.post { sync(true) } }
        button.setOnClickListener {
            MyKeyboardService.isAutoBitik = !MyKeyboardService.isAutoBitik
            onBitikModeChanged.invoke(MyKeyboardService.isAutoBitik)
        }
        return button
    }

    class GlyphView(context: android.content.Context, private val label: String, sizePx: Float, color: Int, face: Typeface) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = sizePx; this.color = color; typeface = face }
        private val bounds = Rect()
        init { paint.getTextBounds(label, 0, label.length, bounds) }

        override fun onDraw(canvas: Canvas) {
            canvas.drawText(label, width / 2f - bounds.exactCenterX(), height / 2f - bounds.exactCenterY(), paint)
        }
    }
}
