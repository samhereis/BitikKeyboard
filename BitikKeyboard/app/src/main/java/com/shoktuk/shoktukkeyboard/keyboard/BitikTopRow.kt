package com.shoktuk.shoktukkeyboard.keyboard

import JSTranscriber
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import com.shoktuk.shoktukkeyboard.suggestions.SuggestionViews
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import com.shoktuk.shoktukkeyboard.keyboard.MyKeyboardService.Companion.context
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.InputText_Transcribed
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.InputText_Transcribed_Alt
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.inputText_LastWord
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.text_Original
import com.shoktuk.shoktukkeyboard.project.data.Arabic_Status
import com.shoktuk.shoktukkeyboard.project.data.Kirilisa_Status
import com.shoktuk.shoktukkeyboard.project.data.Latin_Status
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.arabicStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.kirilisaStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.writingSystem
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.suggestionsEnabled
import com.shoktuk.shoktukkeyboard.project.data.TextTranscription
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.project.screens.settings.loadSavedStrings
import com.shoktuk.shoktukkeyboard.ui.theme.ButtonStyle
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme

/** The top row of the Bitik keyboard: the shared row and buttons around a centre that is the Bitik suggestion strip, the typed read-out or the saved strings. */
object BitikTopRow {
    fun createTopRow(
        service: InputMethodService, buttonHeight: Int, mode: TextTranscription, onModeChange: (KeyboardMode) -> Unit, onAlphabetChange: () -> Unit
    ): LinearLayout {
        val rowLayout = TopRowParts.row(service, buttonHeight)
        val buttons = TopRowParts.sideButtons(service, buttonHeight, onModeChange, onAlphabetChange)
        val jsTranscriber = JSTranscriber(service)
        var spreadCentre: ViewGroup? = null

        val centre: View = if (context.suggestionsEnabled(WritingSystem.Bitik)) {
            val strip = BitikSuggestionStrip.createContainer(service, buttonHeight)
            spreadCentre = strip
            TypedEvents.onTypedListener.addOnTypedListener(strip) {
                strip.post { BitikSuggestionStrip.update(service.currentInputConnection, jsTranscriber, strip) }
            }
            strip
        } else if (mode == TextTranscription.On) {
            val lastWordContainer = TopRowParts.lastWordContainer(service, buttonHeight, leftToRight = false)
            spreadCentre = lastWordContainer
            TypedEvents.onTypedListener.addOnTypedListener(lastWordContainer) {
                lastWordContainer.post {
                    updateLastWord(service.currentInputConnection, jsTranscriber, lastWordContainer, KeyboardTheme.getSystemButtonStyle(service))
                    lastWordContainer.requestLayout()
                    lastWordContainer.invalidate()
                }
            }
            lastWordContainer
        } else {
            TopRowParts.savedStringsRow(service, buttonHeight)
        }
        TopRowParts.assemble(rowLayout, buttons, centre)

        BitikSuggestionStrip.sideButtons = if (context.suggestionsEnabled(WritingSystem.Bitik)) buttons.all else emptyList()
        spreadCentre?.let { TopRowSpacing.spreadEvenly(rowLayout, it, it) }
        TopRowSpacing.flatten(*buttons.all.toTypedArray())
        return rowLayout
    }

    fun updateLastWord(inputConnection: InputConnection?, transcriber: JSTranscriber, container: LinearLayout?, buttonStyle: ButtonStyle?) {
        LastWord.readBitik(inputConnection, transcriber)

        if (container == null) {
            return
        }
        if (buttonStyle == null) {
            return
        }

        container.removeAllViews()
        if (text_Original.isEmpty()) {
            return
        }

        // The same card every suggestion uses, holding the typed word's two-floor Bitik reading.
        val cardHeight = (container.height * 0.94f).toInt().coerceAtLeast(1)
        val literal = BitikSuggestionStrip.literalView(container.context, InputText_Transcribed, InputText_Transcribed_Alt, 0f, cardHeight)
        container.addView(SuggestionViews.card(container.context, cardHeight, literal, null) {})
    }
}