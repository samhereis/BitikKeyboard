package com.shoktuk.shoktukkeyboard.keyboard

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import com.shoktuk.shoktukkeyboard.keyboard.MyKeyboardService.Companion.context
import com.shoktuk.shoktukkeyboard.project.data.Arabic_Status
import com.shoktuk.shoktukkeyboard.project.data.Kirilisa_Status
import com.shoktuk.shoktukkeyboard.project.data.Mongol_Status
import com.shoktuk.shoktukkeyboard.project.data.Mongol_Variant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.mongolStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.mongolVariant
import com.shoktuk.shoktukkeyboard.project.data.Latin_Status
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.arabicStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.kirilisaStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.writingSystem
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.project.screens.settings.loadSavedStrings
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme

/** Tells the top row's Auto Bitik button, the suggestion glow and the settings switch that the setting changed. */
object onBitikModeChanged {
    private val listeners = mutableListOf<(Boolean) -> Unit>()

    fun addListener(listener: (Boolean) -> Unit) {
        listeners.add(listener)
    }

    fun invoke(isActive: Boolean) {
        listeners.forEach { it(isActive) }
    }
}

/**
 * What every top row shares, once: the row itself, the label of the alphabet switch, the six buttons and the order they sit in,
 * the saved-strings row and the last-word container. [BitikTopRow] and [AlphabetTopRow] only decide what goes in the centre.
 */
object TopRowParts {
    /** The face of the alphabet-switch button: the keyboard it switches to. */
    fun alphabetLabel(): String {
        if (context.latinStatus == Latin_Status.Off && context.kirilisaStatus == Kirilisa_Status.Off && context.arabicStatus == Arabic_Status.Off && context.mongolStatus == Mongol_Status.Off) return "😎"
        return when (context.writingSystem) {
            WritingSystem.Latin -> "А"
            WritingSystem.Kiril -> "ж"
            WritingSystem.Arab -> "س"
            WritingSystem.Mongol -> "ᠮ"
            else -> "𐰌"
        }
    }

    class SideButtons(val switchLanguage: View, val star: View, val emoji: View, val resize: View, val gear: View) {
        val all: List<View> get() = listOf(switchLanguage, star, emoji, resize, gear)
    }

    fun sideButtons(service: InputMethodService, buttonHeight: Int, onModeChange: (KeyboardMode) -> Unit, onAlphabetChange: () -> Unit): SideButtons {
        val switchLanguage = TopRowButtons.text(service = service, text = alphabetLabel(), buttonHeight = buttonHeight, onClick = { onAlphabetChange() }, applyBitikFont = true)
        val star = TopRowButtons.drawable(service = service, drawableRes = com.shoktuk.shoktukkeyboard.R.drawable.ic_key_star, buttonHeight = buttonHeight, onClick = { onModeChange(KeyboardMode.SavedStrings) })
        val emoji = TopRowButtons.text(service = service, text = "😀", buttonHeight = buttonHeight, onClick = { onModeChange(KeyboardMode.Emojis) })
        // Resize mode (keyboard height and position), just left of the settings key.
        val resize = TopRowButtons.drawable(service = service, drawableRes = com.shoktuk.shoktukkeyboard.R.drawable.ic_key_resize, buttonHeight = buttonHeight, onClick = { onModeChange(KeyboardMode.Resize) })
        val gear = TopRowButtons.drawable(service = service, drawableRes = com.shoktuk.shoktukkeyboard.R.drawable.ic_key_settings, buttonHeight = buttonHeight, onClick = { onModeChange(KeyboardMode.Settings) })
        return SideButtons(switchLanguage, star, emoji, resize, gear)
    }

    /** A finished top row: the row itself, the five buttons and Auto Bitik, with the centre in the middle. */
    class Built(val row: LinearLayout, val buttons: SideButtons, val autoBitik: View) {
        /** Every button but the centre. */
        val sideButtons: List<View> get() = buttons.all + autoBitik
    }

    /** The buttons that step aside while a suggestion strip holds items (empty when the row has no strip). */
    var hideable: List<View> = emptyList()

    fun showSideButtons(show: Boolean) {
        hideable.forEach { it.visibility = if (show) View.VISIBLE else View.GONE }
    }

    /** The one way to put a top row together: the shared buttons in their order, Auto Bitik right after the emoji button, [centre] among them. */
    fun build(service: InputMethodService, buttonHeight: Int, onModeChange: (KeyboardMode) -> Unit, onAlphabetChange: () -> Unit, centre: View): Built {
        val row = row(service, buttonHeight)
        val buttons = sideButtons(service, buttonHeight, onModeChange, onAlphabetChange)
        assemble(row, buttons, centre)
        val autoBitik = TopRowButtons.autoBitik(service, buttonHeight)
        row.addView(autoBitik, row.indexOfChild(centre))
        return Built(row, buttons, autoBitik)
    }

    fun row(service: InputMethodService, buttonHeight: Int): LinearLayout = LinearLayout(service).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        clipToPadding = false
        clipChildren = false
        minimumHeight = buttonHeight
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = MyKeyboardService.buttonMargin
            bottomMargin = MyKeyboardService.buttonMargin
        }
    }

    /** The buttons and the centre in their one order: switch, star, emoji, centre, resize, settings. */
    fun assemble(row: LinearLayout, buttons: SideButtons, centre: View) {
        row.addView(buttons.switchLanguage)
        row.addView(buttons.star)
        row.addView(buttons.emoji)
        row.addView(centre)
        row.addView(buttons.resize)
        row.addView(buttons.gear)
    }

    /** The row of the user's saved strings, one button each. */
    fun savedStringsRow(service: InputMethodService, buttonHeight: Int): HorizontalScrollView {
        val scrollView = HorizontalScrollView(service).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val inner = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val items = loadSavedStrings(service, MyKeyboardService.current_writingSystem)
        val maxItemWidth = (service.resources.displayMetrics.widthPixels * 0.5f).toInt()
        if (items.isEmpty()) items.add(" ")
        for (clipText in items) {
            val preview = if (clipText.length > 20) clipText.take(19) + "…" else clipText
            val itemView = SystemKeyBuilder.systemButton_Text(
                service = service, text = " $preview ", buttonHeight = buttonHeight, bald = false,
                style = KeyboardTheme.getLetterButtonStyle_Normal(inner.context), weight = 0f, applyBitikFont = true,
                onClick = { onKeyPressed?.invoke(service.currentInputConnection, clipText, false) })
            itemView.setPadding(25, 0, 25, 0)
            itemView.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, buttonHeight).apply { marginEnd = MyKeyboardService.buttonMargin }
            itemView.measure(View.MeasureSpec.makeMeasureSpec(maxItemWidth, View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(buttonHeight, View.MeasureSpec.EXACTLY))
            inner.addView(itemView)
        }
        scrollView.addView(inner)
        return scrollView
    }

    /** The empty box the centre of a row draws its last word or its suggestions in. */
    fun lastWordContainer(service: InputMethodService, buttonHeight: Int, leftToRight: Boolean): LinearLayout = LinearLayout(service).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        clipToPadding = false
        clipChildren = false
        if (leftToRight) {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            textDirection = View.TEXT_DIRECTION_LTR
        }
        layoutParams = LinearLayout.LayoutParams(0, buttonHeight, 1f).apply {
            marginStart = MyKeyboardService.buttonMargin
            marginEnd = MyKeyboardService.buttonMargin
        }
    }
}
