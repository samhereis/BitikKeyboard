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
    /** The transcriber of the row in use, so auto reading can read the word being typed. */
    var transcriber: JSTranscriber? = null

    fun createTopRow(
        service: InputMethodService, buttonHeight: Int, mode: TextTranscription, onModeChange: (KeyboardMode) -> Unit, onAlphabetChange: () -> Unit
    ): LinearLayout {
        val jsTranscriber = JSTranscriber(service)
        transcriber = jsTranscriber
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
        val built = TopRowParts.build(service, buttonHeight, onModeChange, onAlphabetChange, centre)
        val rowLayout = built.row
        val buttons = built.buttons
        TopRowParts.hideable = if (context.suggestionsEnabled(WritingSystem.Bitik)) built.sideButtons else emptyList()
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

        // The same card every suggestion uses, holding the typed word's two-floor reading (Latin or Cyrillic, as the suggestions are
        // spelled); tapping it replaces the Bitik word with that reading.
        val cardHeight = (container.height * 0.94f).toInt().coerceAtLeast(1)
        val ctx = MyKeyboardService.context
        val raw = text_Original.takeLastWhile { it.isLetter() }
        val typed = InputText_Transcribed
        val literal = BitikSuggestionStrip.literalView(container.context, BitikSuggestionStrip.inScript(ctx, typed), BitikSuggestionStrip.inScript(ctx, InputText_Transcribed_Alt), 0f, cardHeight)
        container.addView(SuggestionViews.card(container.context, cardHeight, literal, null) {
            com.shoktuk.shoktukkeyboard.suggestions.WordSuggestionEngine.learnTaken(null, BitikReadings.toCyrillic(typed))
            MyKeyboardService.replaceWord(inputConnection, raw.length, BitikSuggestionStrip.readingText(ctx, typed, text_Original.dropLast(raw.length)))
        })
    }
}