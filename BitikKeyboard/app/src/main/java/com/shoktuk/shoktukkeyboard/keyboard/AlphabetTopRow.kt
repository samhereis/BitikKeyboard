package com.shoktuk.shoktukkeyboard.keyboard

import JSTranscriber_Alphabet
import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.inputmethodservice.InputMethodService
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardRuntime
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.InputText_Transcribed
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.inputText_LastWord
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.text_Original
import com.shoktuk.shoktukkeyboard.project.data.Arabic_Status
import com.shoktuk.shoktukkeyboard.project.data.BitikTranscriptionAlphabets
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikTranscriptionAlphabets
import com.shoktuk.shoktukkeyboard.suggestions.SuggestionNeighbours
import com.shoktuk.shoktukkeyboard.suggestions.SuggestionViews
import com.shoktuk.shoktukkeyboard.suggestions.WordSuggestionEngine
import com.shoktuk.shoktukkeyboard.project.data.Kirilisa_Status
import com.shoktuk.shoktukkeyboard.project.data.Latin_Status
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.arabicStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.kirilisaStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinStatus
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.writingSystem
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.suggestionsEnabled
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.suggestionTranscription
import com.shoktuk.shoktukkeyboard.project.data.TextTranscription
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.ui.theme.ButtonStyle
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme

/** The top row of the Latin, Kiril and Arab keyboards: the shared row and buttons around the Auto-Bitik glow slot that holds the suggestion strip. */
object AlphabetTopRow {
    /** The shared runtime context, so the strip also works under the Compose keyboard (which is not a MyKeyboardService). */
    private val context: Context get() = KeyboardRuntime.context

    /** Called with true when the top row's own buttons should show, false when the strip takes the whole row. The old top row shows/hides its views; Compose sets this. */
    var onButtonsVisible: (Boolean) -> Unit = { TopRowParts.showSideButtons(it) }
    /** The Auto Bitik glow: round the whole centre slot when there is no suggestion strip, otherwise round the Bitik card only. */
    private var slotGlow: NewGlowDrawable? = null
    private val cardGlow = NewGlowDrawable().apply {
        cornerRadius = 100f  // more than half the chip's height: a pill
        verticalInset = 3f * android.content.res.Resources.getSystem().displayMetrics.density  // a slimmer pill
        innerGlowWidth = 4f
        innerGlowBlur = 14
        refreshFilters()
    }
    private var glowOnStrip = false
    private var spacingRefresh: (() -> Unit)? = null
    private var cardShown = false

    private fun applyGlow(animate: Boolean) {
        val on = MyKeyboardService.isAutoWriteBitikMode
        fun drive(g: NewGlowDrawable?, show: Boolean) {
            g ?: return
            if (show) {
                g.startRotating()
                if (animate) g.animateAlpha(1f, 400L, null) else g.setVisibleAlpha(1f)
            } else if (animate) g.animateAlpha(0f, 400L) { g.stopRotating() } else { g.setVisibleAlpha(0f); g.stopRotating() }
        }
        drive(slotGlow, on && !glowOnStrip)
        drive(cardGlow, on && glowOnStrip && cardShown)
        spacingRefresh?.invoke()
    }

    private fun squareUp(service: InputMethodService, view: View, size: Int) {
        val inset = (service.resources.displayMetrics.density * 3).toInt()
        view.layoutParams = LinearLayout.LayoutParams(size, size)
        view.background = android.graphics.drawable.InsetDrawable(
            KeyboardTheme.createDrawableFromStyle(service, KeyboardTheme.getSystemButtonStyle(service)), inset, inset, inset, inset
        )
    }

    fun createTopRow(
        service: InputMethodService, buttonHeight: Int, mode: TextTranscription, onModeChange: (KeyboardMode) -> Unit, onAlphabetChange: () -> Unit
    ): LinearLayout {
        val jsTranscriber = JSTranscriber_Alphabet(service)

        val newGlow = NewGlowDrawable().apply { cornerRadius = 100f; verticalInset = 3f * android.content.res.Resources.getSystem().displayMetrics.density }
        slotGlow?.stopRotating()
        slotGlow = newGlow
        cardGlow.stopRotating()
        glowOnStrip = false
        applyGlow(false)

        val centerSlot = FrameLayout(service).apply {
            background = newGlow
            val gap = (service.resources.displayMetrics.density * 6).toInt()
            setPadding(gap, 0, gap, 0)
            layoutParams = LinearLayout.LayoutParams(0, buttonHeight, 1f)
            clipToPadding = false
            clipChildren = false
            isClickable = true
            isFocusable = true
        }

        val lastWordContainer = TopRowParts.lastWordContainer(service, buttonHeight, leftToRight = true).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }

        centerSlot.addView(lastWordContainer)
        val built = TopRowParts.build(service, buttonHeight, onModeChange, onAlphabetChange, centerSlot)
        val rowLayout = built.row
        val buttons = built.buttons
        val autoBitik = built.autoBitik
        TopRowParts.hideable = built.sideButtons
        spacingRefresh = null  // set below, once the row is final

        // Latin and Kiril: the five side buttons are square (1:1) and tighter, so the suggestions get the room.
        if (context.writingSystem == WritingSystem.Latin || context.writingSystem == WritingSystem.Kiril) {
            buttons.all.forEach { squareUp(service, it, buttonHeight) }
            autoBitik.layoutParams = LinearLayout.LayoutParams(buttonHeight, buttonHeight)
        }

        TypedEvents.onTypedListener.addOnTypedListener(lastWordContainer) {
            lastWordContainer.post {
                updateLastWord(
                    service.currentInputConnection, jsTranscriber, lastWordContainer, KeyboardTheme.getSystemButtonStyle(service)
                )
                lastWordContainer.requestLayout()
                lastWordContainer.invalidate()
            }
        }

        onBitikModeChanged.addListener { active ->
            rowLayout.post { applyGlow(true) }
        }

        spacingRefresh = TopRowSpacing.spreadEvenly(rowLayout, centerSlot, lastWordContainer)
        TopRowSpacing.flatten(*buttons.all.toTypedArray())
        return rowLayout
    }

    fun updateLastWord(inputConnection: InputConnection?, transcriber: JSTranscriber_Alphabet, container: LinearLayout?, buttonStyle: ButtonStyle?) {
        val configure = WordSuggestionEngine.configurator(context)
        // A lookup still running for an older state of the text must not draw over this one.
        com.shoktuk.shoktukkeyboard.suggestions.SuggestionWorker.cancel()

        LastWord.extract(inputConnection)
        InputText_Transcribed = transcriber.getTranscription(inputText_LastWord).orEmpty().ifEmpty { inputText_LastWord }

        InputText_Transcribed = TranscriptionProccessor().processTranscription_alphabet(InputText_Transcribed, context)

        if (container == null) {
            return
        }
        if (buttonStyle == null) {
            return
        }

        // Password, e-mail and similar fields get nothing here at all (not even the Bitik read-out of what is typed).
        if (!MyKeyboardService.canSuggest()) { container.removeAllViews(); onButtonsVisible(true); glowOnStrip = false; applyGlow(false); return }
        val suggests = (context.writingSystem == WritingSystem.Latin || context.writingSystem == WritingSystem.Kiril || context.writingSystem == WritingSystem.Arab) && context.suggestionsEnabled(context.writingSystem)
        if (!suggests) {
            container.removeAllViews()
            // Suggestions off: just the Bitik spelling, in the same card every suggestion uses; tapping it replaces the typed word.
            // It has the row to itself, like any suggestion.
            val readOut = SuggestionViews.hasVisibleText(InputText_Transcribed)
            onButtonsVisible(!readOut)
            glowOnStrip = false
            applyGlow(false)
            if (!readOut) return
            val cardHeight = (container.height * 0.94f).toInt().coerceAtLeast(1)
            container.addView(SuggestionViews.wordCard(container.context, cardHeight, InputText_Transcribed, bitik = true) {
                if (inputText_LastWord.isNotBlank() && inputConnection != null) {
                    com.shoktuk.shoktukkeyboard.suggestions.WordSuggestionEngine.learnTaken(inputText_LastWord)
                    MyKeyboardService.replaceWord(inputConnection, inputText_LastWord.length, InputText_Transcribed)
                    InputText_Transcribed = ""
                }
            })
            return
        }

        // A scrollable strip: first the Bitik transcription (if switched on), then completions.
        val bitikOn = context.bitikTranscriptionAlphabets == BitikTranscriptionAlphabets.On
        val cardHeight = (container.height * 0.94f).toInt().coerceAtLeast(1)
        val last = inputText_LastWord
        val bitikWord = InputText_Transcribed
        val writingSystem = context.writingSystem
        val showCyrillic = writingSystem != WritingSystem.Kiril && context.suggestionTranscription(writingSystem)

        // Rebuilds the whole strip in one go: the Bitik card, then the completions.
        fun build(words: List<WordSuggestionEngine.Suggestion>, typed: String) {
            cardShown = false
            val strip = SuggestionViews.beginStrip(container)
            // A letter with no Bitik reading gets no (blank) card.
            if (bitikOn && SuggestionViews.hasVisibleText(bitikWord) && last.isNotBlank()) {
                strip.addWord(cardHeight, bitikWord, bitik = true) {
                    com.shoktuk.shoktukkeyboard.suggestions.WordSuggestionEngine.learnTaken(last)
                    MyKeyboardService.replaceWord(inputConnection, last.length, bitikWord)
                }
                    .also { it.foreground = cardGlow; cardShown = true }
            }
            // The aurora belongs to the Bitik card alone, not to the whole strip.
            glowOnStrip = true
            applyGlow(false)
            val firstCards = strip.row.childCount
            for (suggestion in words) {
                val word = suggestion.word
                // Latin words show their Cyrillic spelling, Arabic ones their Latin spelling.
                val cyrillic = if (showCyrillic) (if (writingSystem == WritingSystem.Arab) suggestion.latin else suggestion.cyr) else null
                strip.addWord(cardHeight, word, transcription = cyrillic, onHold = { second ->
                    com.shoktuk.shoktukkeyboard.suggestions.LearnedWords.learn(suggestion.cyr)
                    MyKeyboardService.replaceWord(inputConnection, typed.length, "$second ", autoSpace = true)
                }) {
                    com.shoktuk.shoktukkeyboard.suggestions.LearnedWords.learn(suggestion.cyr)
                    MyKeyboardService.replaceWord(inputConnection, typed.length, "$word ", autoSpace = true)
                }
            }
            // Nothing in the dictionaries comes near the typed word: offer to add it, shown as «word» after the Bitik card.
            var offersAdd = false
            val newWord = com.shoktuk.shoktukkeyboard.suggestions.CustomWords.normalized(typed)
            if (typed.length >= 2 && newWord != null && words.none { WordSuggestionEngine.startsWithTyped(it.word, typed) }) {
                offersAdd = true
                strip.addWord(cardHeight, "«$newWord»") {
                    com.shoktuk.shoktukkeyboard.suggestions.CustomWords.add(context, newWord)
                    MyKeyboardService.replaceWord(inputConnection, typed.length, "$newWord ", autoSpace = true)
                }
            }
            // Any suggestion, even just the first word, takes the whole row.
            onButtonsVisible(firstCards + words.size + (if (offersAdd) 1 else 0) == 0)
        }

        // Only the trailing letters are a word being typed ("." and "," stay in the text).
        val typed = inputText_LastWord.takeLastWhile { it.isLetter() || it == '-' }
        if (typed.isEmpty() || inputConnection == null) { build(emptyList(), typed); return }
        val neighbours = SuggestionNeighbours.pairs
        // The search runs on the suggestion thread. The strip is rebuilt in one go when it is done (a newer key press drops
        // it), so what is on screen, side buttons included, stays as it is meanwhile instead of flashing empty.
        // Building a chip costs a view each, so only the best few are shown (the strip scrolls).
        com.shoktuk.shoktukkeyboard.suggestions.SuggestionWorker.submit({
            configure()
            WordSuggestionEngine.completions(typed, 16, neighbours)
        }) { words -> build(words, typed) }
    }
}
