package com.shoktuk.shoktukkeyboard.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color as ComposeColor
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikFont
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toDrawable
import androidx.core.graphics.toColorInt
import com.shoktuk.shoktukkeyboard.R
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardRuntime
import com.shoktuk.shoktukkeyboard.project.data.BitikFont
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardHeight
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

data class ButtonStyle(
    var fillColor: String, val borderColor: String, val borderWidthDp: Int, val cornerRadiusDp: Int, val textColor: String, val textSizeSp: Float
)

object KeyboardTheme {

    var hintsOnTrailing = true

    private const val BASE_SCREEN_WIDTH_DP = 350f
    private const val MAX_SCALE_FACTOR = 1.5f
    const val KEY_MARGIN_DP = 0
    const val KEY_MARGIN_DP_OnlyVisual_H = 2
    const val KEY_MARGIN_DP_OnlyVisual_V = 6

    const val BOTTOM_ROW_KEY_GAP_DP = 6f

    private val BASE_LETTER_TEXT_SIZE_SP = 19
    private val BASE_LETTER_TEXT_SIZE_SP_NOHINT = 21
    private val BASE_SYSTEM_TEXT_SIZE_SP = 17

    const val SHIFT_ICON_FILE = "icons/shift_icon.png"
    const val SHIFT_ICON_FILE_Filled = "icons/shiftfilled_icon.png"
    const val BOOKMARK_ICON = "icons/bookmark_icon.png"
    const val DELETE_ICON_FILE = "icons/delete_icon.png"
    const val LANGUAGE_ICON_FILE = "icons/icon_language.png"
    const val SPACE_ICON_FILE = "icons/space_icon.png"

    const val ENTER_ICON_FILE = "icons/enter_icon.png"
    const val ENTER_SEARCH_ICON_FILE = "icons/enter_search_icon.png"
    const val ENTER_GO_ICON_FILE = "icons/enter_go_icon.png"
    const val ENTER_SEND_ICON_FILE = "icons/enter_send_icon.png"
    const val ENTER_DONE_ICON_FILE = "icons/enter_done_icon.png"
    const val ENTER_NEXT_ICON_FILE = "icons/enter_next_icon.png"

    /** The action Enter performs for a field's ime options: none when the field wants a plain new line (IME_FLAG_NO_ENTER_ACTION). */
    fun enterAction(imeOptions: Int): Int =
        if (imeOptions and android.view.inputmethod.EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) android.view.inputmethod.EditorInfo.IME_ACTION_UNSPECIFIED
        else imeOptions and android.view.inputmethod.EditorInfo.IME_MASK_ACTION

    /** Whether Enter runs an editor action (rather than typing a new line) for [action]. */
    fun isEditorAction(action: Int): Boolean = when (action) {
        android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH, android.view.inputmethod.EditorInfo.IME_ACTION_GO,
        android.view.inputmethod.EditorInfo.IME_ACTION_NEXT, android.view.inputmethod.EditorInfo.IME_ACTION_SEND,
        android.view.inputmethod.EditorInfo.IME_ACTION_DONE, android.view.inputmethod.EditorInfo.IME_ACTION_PREVIOUS -> true
        else -> false
    }

    fun enterIconFor(action: Int): String = when (action) {
        android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH -> ENTER_SEARCH_ICON_FILE
        android.view.inputmethod.EditorInfo.IME_ACTION_GO -> ENTER_GO_ICON_FILE
        android.view.inputmethod.EditorInfo.IME_ACTION_NEXT -> ENTER_NEXT_ICON_FILE
        android.view.inputmethod.EditorInfo.IME_ACTION_SEND -> ENTER_SEND_ICON_FILE
        android.view.inputmethod.EditorInfo.IME_ACTION_DONE -> ENTER_DONE_ICON_FILE
        else -> ENTER_ICON_FILE
    }

    private var cachedPalette: List<String>? = null
    private var cachedZamanchakTypeface: android.graphics.Typeface? = null
    private var cachedZamanchakRes = 0

    private var cachedNight: Boolean? = null

    fun invalidateColorCache() {
        cachedPalette = null
    }

    /** The Zamanchak the user picked; the first one when they picked the system font. */
    fun zamanchakRes(context: Context): Int = if (context.bitikFont == BitikFont.Zamanchak2) R.font.zamanchak_2 else R.font.zamanchak

    /**
     * The picked Zamanchak typeface, loaded once and cached; null (system default) when the user picked the system font.
     * Callers still need to check whether the currently active script is actually Bitik before applying this to a TextView.
     */
    fun bitikTypeface(context: Context): android.graphics.Typeface? =
        if (context.bitikFont == BitikFont.System) null else zamanchakTypeface(context)

    /** A Zamanchak even with the system font picked: system fonts have no Old Turkic glyphs. */
    fun zamanchakTypeface(context: Context): android.graphics.Typeface? {
        val res = zamanchakRes(context)
        if (res != cachedZamanchakRes) {
            cachedZamanchakTypeface = androidx.core.content.res.ResourcesCompat.getFont(context, res)
            cachedZamanchakRes = res
        }
        return cachedZamanchakTypeface
    }

    private var cachedOldUyghurTypeface: android.graphics.Typeface? = null

    /** Noto Serif Old Uyghur (OFL), bundled: Android has no system font for the Old Uyghur block. */
    fun oldUyghurTypeface(context: Context): android.graphics.Typeface? =
        cachedOldUyghurTypeface ?: androidx.core.content.res.ResourcesCompat.getFont(context, R.font.noto_serif_old_uyghur)
            .also { cachedOldUyghurTypeface = it }

    /** Old Turkic text keeps the user's chosen Bitik font, falling back to Zamanchak; anything else uses [normal]. */
    fun typefaceFor(context: Context, text: CharSequence, normal: android.graphics.Typeface? = null): android.graphics.Typeface? {
        val hasOldTurkic = text.codePoints().anyMatch { it in 0x10C00..0x10C4F }
        return if (hasOldTurkic) (bitikTypeface(context) ?: zamanchakTypeface(context)) else normal
    }

    /**
     * The button types a key can have (`buttonType_lowerCase` / `buttonType_uppercase` in the layouts), which are also the
     * slots of [getDynamicColorPalette]. iOS uses the same numbers. Dashed outline = a new letter (differs from the
     * standard layout); indigo is a vowel, orange a consonant (see [KeyMark]).
     */
    object ButtonType {
        const val STANDARD = 1
        /** Vowel: Bitik vowels, and a new vowel in the other alphabets. */
        const val VOWEL = 4
        /** Consonant: Bitik special letters, and a new consonant in the other alphabets. */
        const val CONSONANT = 5
        const val SYSTEM = 6
    }

    fun getCachedPalette(): List<String> {
        // Also rebuilt when the theme flipped without anyone clearing the cache (the Compose keyboard never did): the suggestion strip's text
        // kept the dark theme's near-white on a light keyboard.
        val night = isNight()
        if (cachedPalette == null || cachedNight != night) {
            cachedPalette = getDynamicColorPalette(night)
            cachedNight = night
        }

        return cachedPalette!!
    }

    fun getDynamicColorPalette(isDark: Boolean, context: Context = KeyboardRuntime.context): List<String> {
        val isS = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

        val scheme = when {
            isS && isDark -> dynamicDarkColorScheme(context)
            isS && !isDark -> dynamicLightColorScheme(context)
            isDark -> darkColorScheme()
            else -> lightColorScheme()
        }

        val scheme_alt = when {
            isS && isDark -> dynamicLightColorScheme(context)
            isS && !isDark -> dynamicDarkColorScheme(context)
            isDark -> lightColorScheme()
            else -> darkColorScheme()
        }

        return if (!isDark) {
            listOf(
                scheme.surfaceContainer.toArgb().toHexColorString(),
                scheme.surfaceContainerLowest.toArgb().toHexColorString(),
                scheme.onSurface.toArgb().toHexColorString(),
                scheme.onSurface.toArgb().toHexColorString(),
                scheme_alt.surfaceTint.toArgb().toHexColorString(),
                scheme_alt.tertiary.toArgb().toHexColorString(),
                scheme.secondaryContainer.toArgb().toHexColorString()
            )
        } else {
            listOf(
                scheme.surfaceContainer.toArgb().toHexColorString(),
                scheme.surfaceContainerHighest.toArgb().toHexColorString(),
                scheme.onSurface.toArgb().toHexColorString(),
                scheme.onSurface.toArgb().toHexColorString(),
                scheme_alt.surfaceTint.toArgb().toHexColorString(),
                scheme_alt.tertiary.toArgb().toHexColorString(),
                scheme.secondaryContainer.toArgb().toHexColorString()
            )
        }
    }

    fun getColor(index: Int): String {
        val palette = getCachedPalette()
        return palette.getOrElse(index) { "#FF00FF" }
    }

    fun Int.toHexColorString(): String = String.format("#%08X", this or 0xFF000000.toInt())

    private fun isNight(): Boolean = (KeyboardRuntime.context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    fun getColorInt(index: Int): Int = getColor(index).toColorInt()

    fun containerBg(): Int = getColorInt(0)

    private fun getScaleFactor(context: Context): Float {
        val density = context.resources.displayMetrics.density
        val screenWidthDp = context.resources.displayMetrics.widthPixels / density
        val scaleFactor = screenWidthDp / BASE_SCREEN_WIDTH_DP
        return scaleFactor.coerceAtMost(MAX_SCALE_FACTOR)
    }

    fun getLetterButtonWidth(context: Context, maxKeyCount: Int = 10): Int {
        val density = context.resources.displayMetrics.density
        val screenWidthDp = context.resources.displayMetrics.widthPixels / density
        val totalMarginDp = (maxKeyCount + KEY_MARGIN_DP) * KEY_MARGIN_DP
        val availableWidthDp = screenWidthDp - totalMarginDp
        val buttonWidthDp = availableWidthDp / maxKeyCount
        return (buttonWidthDp * density).toInt() - KEY_MARGIN_DP
    }

    fun getSystemButtonWidth(context: Context, maxKeyCount: Int = 10): Int {
        return getLetterButtonWidth(context, maxKeyCount) + (getLetterButtonWidth(context) / 4)
    }

    fun getButtonHeight(): Int {
        var setting = KeyboardRuntime.context.keyboardHeight
        var settingDP = dpToPx(KeyboardRuntime.context, setting)
        var screenHeight = KeyboardRuntime.context.resources.displayMetrics.heightPixels

        if (settingDP > screenHeight / 2) {
            var neededHeight = pxToDp(KeyboardRuntime.context, screenHeight / 3)
            return neededHeight
        } else {
            return setting
        }
    }

    private fun getLetterButtonTextSize(context: Context): Float {
        val scaleFactor = getScaleFactor(context)
        return BASE_LETTER_TEXT_SIZE_SP * scaleFactor
    }

    private fun getLetterButtonTextSize_NoTranscription(context: Context): Float {
        val scaleFactor = getScaleFactor(context)
        return BASE_LETTER_TEXT_SIZE_SP_NOHINT * scaleFactor
    }

    /**
     * The hints (the small reading in a key's corners) keep one size in dp, whatever the screen width or the system font size is:
     * the keys grow with the screen, the hints must not follow them. The old and the Compose keyboard both use this.
     */
    const val HINT_TEXT_SIZE_DP = 9.5f

    @Suppress("UNUSED_PARAMETER")
    fun getHintButtonTextSize(context: Context): Float = HINT_TEXT_SIZE_DP

    private fun getSystemButtonTextSize(context: Context): Float {
        val scaleFactor = getScaleFactor(context)
        return BASE_SYSTEM_TEXT_SIZE_SP * scaleFactor
    }

    fun dpToPx(context: Context, dp: Int): Int = (dp * context.resources.displayMetrics.density).toInt()
    fun pxToDp(context: Context, px: Int): Int {
        var density = context.resources.displayMetrics.density
        return (px / context.resources.displayMetrics.density).toInt()
    }

    fun createDrawableFromStyle(context: Context, style: ButtonStyle): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(style.fillColor.toColorInt())
            cornerRadius = dpToPx(context, style.cornerRadiusDp).toFloat()
            setStroke(dpToPx(context, style.borderWidthDp), style.borderColor.toColorInt())
        }
    }

    fun loadAssetDrawable(context: Context, assetPath: String): Drawable? {
        return try {
            context.assets.open(assetPath).use { input ->
                val bitmap = BitmapFactory.decodeStream(input)
                bitmap.toDrawable(context.resources)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getLetterButtonStyle_Normal(context: Context, showTranscription: Boolean = false): ButtonStyle {
        val textSizeSp = if (!showTranscription || KeyboardRuntime.writingSystem == WritingSystem.Latin) getLetterButtonTextSize_NoTranscription(context)
        else getLetterButtonTextSize(context)

        return ButtonStyle(
            fillColor = getColor(1), borderColor = getColor(1), borderWidthDp = 0, cornerRadiusDp = 10, textColor = getColor(2), textSizeSp = textSizeSp
        )
    }

    fun getLetterButtonStyle_UpperCase(context: Context, showTranscription: Boolean = false): ButtonStyle {
        val textSizeSp = if (!showTranscription || KeyboardRuntime.writingSystem == WritingSystem.Latin) getLetterButtonTextSize_NoTranscription(context)
        else getLetterButtonTextSize(context)

        val textColorHex = if (KeyboardRuntime.writingSystem == WritingSystem.Latin) getColor(2)
        else getColor(3)

        return ButtonStyle(
            fillColor = getColor(1), borderColor = getColor(1), borderWidthDp = 0, cornerRadiusDp = 10, textColor = textColorHex, textSizeSp = textSizeSp
        )
    }

    fun getSystemButtonStyle(context: Context, backgroundColor: Int = 6, textColor: Int = 1): ButtonStyle {
        return ButtonStyle(
            fillColor = getColor(6), borderColor = getColor(1), borderWidthDp = 0, cornerRadiusDp = 10, textColor = getColor(2), textSizeSp = getSystemButtonTextSize(context)
        )
    }
}

private val colorLabels = listOf(
    "0 – keyboard bg", "1 – letter key bg", "2 – key text", "3 – key text caps", "4 – vowel key bg", "5 – special key bg", "6 – function keys"
)

@Composable
private fun KeyboardThemeColorsPreview(colors: List<String>) {
    val composeColors = colors.map { hex ->
        runCatching { ComposeColor(hex.toColorInt()) }.getOrElse { ComposeColor.Gray }
    }
    val bg = composeColors.getOrElse(0) { ComposeColor.White }
    val textColor = composeColors.getOrElse(2) { ComposeColor.Black }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        composeColors.forEachIndexed { index, color ->
            Row(
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center, modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(color)
                ) {
                    Text(
                        text = "a", color = textColor, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Column {
                    Text(
                        text = colorLabels.getOrElse(index) { "[$index]" }, style = MaterialTheme.typography.bodySmall, color = textColor
                    )
                    Text(
                        text = colors.getOrElse(index) { "" }, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Preview(name = "KeyboardTheme – Light", showBackground = true)
@Composable
private fun KeyboardThemePreview_Light() {
    val context = LocalContext.current
    KeyboardThemeColorsPreview(KeyboardTheme.getDynamicColorPalette(false, context))
}

@Preview(name = "KeyboardTheme – Dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun KeyboardThemePreview_Dark() {
    val context = LocalContext.current
    KeyboardThemeColorsPreview(KeyboardTheme.getDynamicColorPalette(true, context))
}