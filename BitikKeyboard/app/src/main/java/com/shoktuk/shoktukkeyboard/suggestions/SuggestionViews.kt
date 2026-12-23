package com.shoktuk.shoktukkeyboard.suggestions

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme

/** The building blocks every script's suggestion bar shares: a scrolling strip and the card that sits in it. */
object SuggestionViews {
    /** A horizontal strip whose cards fade out at both ends. Add cards to [Strip.row]. */
    class Strip(val scroll: HorizontalScrollView, val row: LinearLayout) {
        /** Adds a card holding one word (in the Bitik font when [bitik]) with an optional transcription; returns it. */
        fun addWord(height: Int, word: String, bitik: Boolean = false, transcription: String? = null, onHold: ((String) -> Unit)? = null, onClick: () -> Unit): View =
            wordCard(row.context, height, word, bitik, transcription, onHold, onClick).also { row.addView(it) }

        /** Adds a card holding any [main] view (the typed word's two-floor reading); returns it. */
        fun addCard(height: Int, main: View, onClick: () -> Unit): View =
            card(row.context, height, main, null, onClick = onClick).also { row.addView(it) }
    }

    /** True when [text] has something to see: not only whitespace and invisible format characters. */
    fun hasVisibleText(text: String) = text.any { !it.isWhitespace() && Character.getType(it) != Character.FORMAT.toInt() }

    private val fitters = java.util.WeakHashMap<ViewGroup, View.OnLayoutChangeListener>()

    /** Empties [container] and puts a fresh strip in it: the one way every bar starts a rebuild. */
    fun beginStrip(container: ViewGroup): Strip {
        container.removeAllViews()
        return strip(container.context).also { addStrip(container, it) }
    }

    fun strip(context: Context): Strip {
        val density = context.resources.displayMetrics.density
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            clipChildren = false
            clipToPadding = false
        }
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(row, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        return Strip(scroll, row)
    }

    /**
     * Puts [strip] into [container], which clips the strip sideways (it scrolls) but never up or down: the scroll view is made taller than
     * the container, equally above and below, so a cedilla or descender reaching past a card is drawn whole whatever the font or screen.
     */
    fun addStrip(container: ViewGroup, strip: Strip) {
        val extra = (10 * container.resources.displayMetrics.density).toInt()
        // Nothing above the strip may clip it: it reaches past its slot, up, down and sideways.
        var ancestor = container.parent
        container.clipChildren = false
        container.clipToPadding = false
        while (ancestor is ViewGroup) { ancestor.clipChildren = false; ancestor.clipToPadding = false; ancestor = ancestor.parent }
        // Words scroll to the real screen edge: the scroll area spans the whole window width, and the row inside it
        // is padded so the first and last card stay where they were.
        val base = container.height.takeIf { it > 0 } ?: container.layoutParams?.height?.takeIf { it > 0 } ?: 0
        val params = if (container is LinearLayout) LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, base + 2 * extra).apply { gravity = Gravity.CENTER_VERTICAL }
        else FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, base + 2 * extra, Gravity.CENTER_VERTICAL)
        container.addView(strip.scroll, params)

        // The container moves when the side buttons step aside or come back, so the reach to the screen edge is worked out again after every layout.
        var reach = -1 to -1
        fun fit() {
            val windowWidth = container.rootView.width
            if (container.width <= 0 || windowWidth < container.width) return
            val loc = IntArray(2)
            container.getLocationInWindow(loc)
            val left = loc[0].coerceAtLeast(0)
            val right = (windowWidth - loc[0] - container.width).coerceAtLeast(0)
            if (reach == left to right) return
            reach = left to right
            strip.row.setPaddingRelative(left, 0, right, 0)
            val lp = strip.scroll.layoutParams as ViewGroup.MarginLayoutParams
            lp.width = container.width + left + right
            lp.marginStart = -left
            strip.scroll.layoutParams = lp
        }
        fitters.remove(container)?.let { container.removeOnLayoutChangeListener(it) }  // one listener per container, however often the strip is rebuilt
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> fit() }
        fitters[container] = listener
        container.addOnLayoutChangeListener(listener)
        container.post { fit() }
    }

    /** The two sizes every suggestion card uses, as on iOS: the main word 16 and the transcription 9 (dp, so the system font scale never changes them). */
    const val MAIN_DP = 16f
    const val SUB_DP = 9f
    /** The main word's box is this many times its size tall, and the baseline sits this many times its size from the box's top (as a Latin line measures). */
    private const val MAIN_BOX = 1.17f
    private const val MAIN_BASELINE = 0.85f

    /** One line of text in the keyboard's text colour, [px] tall (not sp: the system font scale must not change the strip), in the Bitik font when [bitik] is set. */
    fun text(context: Context, text: String, px: Float, bitik: Boolean = false, alpha: Float = 1f) = TextView(context).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_PX, px)
        setTextColor(KeyboardTheme.getColor(2).toColorInt())
        this.alpha = alpha
        gravity = Gravity.CENTER
        maxLines = 1
        includeFontPadding = false
        typeface = if (bitik) KeyboardTheme.bitikTypeface(context) ?: Typeface.DEFAULT
            else androidx.core.content.res.ResourcesCompat.getFont(context, com.shoktuk.shoktukkeyboard.R.font.balsamiq_sans)
    }

    /** The main word's size in px: [MAIN_DP] whatever the script, whatever the bar height. */
    fun mainPx(context: Context) = MAIN_DP * context.resources.displayMetrics.density

    /**
     * THE suggestion card, the one view every bar and every card uses (Bitik, Latin, Cyrillic and Arabic; the first word and the
     * completions alike; the Bitik bar's typed read-out too), the same as iOS's SuggestionCard. A main view with an optional
     * transcription under it, two lines stacked with no gap or overlap and centred in the card. With no transcription there is no
     * second line, so the main word is simply centred. Nothing else: no scaling, no per-script offsets.
     */
    fun card(context: Context, height: Int, main: View, transcription: String?, onHold: ((String) -> Unit)? = null, onClick: () -> Unit): FrameLayout {
        val density = context.resources.displayMetrics.density
        return FrameLayout(context).apply {
            clipChildren = false
            clipToPadding = false
            setPadding((10 * density).toInt(), 0, (10 * density).toInt(), 0)
            val stack = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                clipChildren = false
                // The main word sits in a box whose height is the same for every script, with its baseline at the same spot in it, so a
                // font's own line height (Arabic's is far taller than Latin's) can never change the space above the transcription.
                val mainSize = MAIN_DP * density
                val box = FrameLayout(context).apply { clipChildren = false; clipToPadding = false }
                // The word gets its own natural height (below), not the box's: a fixed-height parent would cap it and cut the descender. A TextView clips what it draws to its own bounds, and a descender or cedilla (ç, ş, ğ, ÿ) can reach past the font's line box on
                // any font or system font scale. Padding makes the view taller than its text, so nothing is ever cut; the layout
                // below measures from the baseline, so the padding changes nothing visible.
                val pad = (0.35f * mainSize).toInt()
                (main as? TextView)?.setPadding(0, pad, 0, pad)
                main.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
                val baseline = (main as? TextView)?.baseline ?: -1
                val params = if (baseline >= 0) FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, main.measuredHeight, Gravity.CENTER_HORIZONTAL or Gravity.TOP)
                    .apply { topMargin = (MAIN_BASELINE * mainSize - baseline).toInt() }
                else FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, main.measuredHeight, Gravity.CENTER)  // a composite (the typed read-out): centred in the box
                box.addView(main, params)
                addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, (MAIN_BOX * mainSize).toInt()))
                if (!transcription.isNullOrEmpty()) {
                    val subPad = (0.35f * SUB_DP * density).toInt()
                    addView(text(context, transcription, SUB_DP * density, alpha = 0.6f).apply { setPadding(0, subPad, 0, subPad) },
                        LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                            .apply { topMargin = -subPad; bottomMargin = -subPad })
                }
            }
            addView(stack, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, height).apply {
                gravity = Gravity.CENTER_VERTICAL
                marginEnd = (4 * density).toInt()
            }
            setOnClickListener { onClick() }
            // Holding a card that has a transcription inserts that (the small second line) instead of the main word.
            if (onHold != null && !transcription.isNullOrEmpty()) {
                setOnLongClickListener { performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); onHold(transcription); true }
            }
        }
    }

    /** A card holding one word at the main size (in the Bitik font when [bitik]), with an optional transcription. */
    fun wordCard(context: Context, height: Int, word: String, bitik: Boolean = false, transcription: String? = null, onHold: ((String) -> Unit)? = null, onClick: () -> Unit) =
        card(context, height, text(context, word, mainPx(context), bitik), transcription, onHold, onClick)
}
