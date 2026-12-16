package com.shoktuk.shoktukkeyboard.keyboard.core

import Haptics
import android.view.HapticFeedbackConstants
import android.view.inputmethod.InputConnection
import com.shoktuk.shoktukkeyboard.bench.TypingBench
import com.shoktuk.shoktukkeyboard.keyboard.BitikSuggestionStrip
import com.shoktuk.shoktukkeyboard.keyboard.LastWord
import com.shoktuk.shoktukkeyboard.keyboard.TypedEvents
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.wordSeparator
import com.shoktuk.shoktukkeyboard.project.data.WordSeparator
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

/**
 * What happens to the text when a key is pressed. One implementation for both keyboards: smart punctuation, auto reading and
 * auto writing of Bitik, suggestion learning, auto-capital reset and the key feedback.
 */
object KeyPressHandler {
    /** Backspace for both keyboards: removes the selection if there is one, else one character (a surrogate pair or Bitik glyph whole). */
    fun performDelete(ic: InputConnection) {
        if (!ic.getSelectedText(0).isNullOrEmpty()) {
            ic.commitText("", 1)
            TypedEvents.onTypedListener.invoke()
            return
        }
        val before = ic.getTextBeforeCursor(2, 0)
        val deleteCount = when {
            before.isNullOrEmpty() -> 1
            before.length >= 2 && Character.isSurrogatePair(before[0], before[1]) -> 2
            before.toString().contains("\\uD803".toRegex()) -> 2
            else -> 1
        }
        ic.deleteSurroundingText(deleteCount, 0)
        ic.getTextAfterCursor(2, 0)?.let { after ->
            if (after.toString().matches("[\\uD800-\\uDFFF]".toRegex())) ic.deleteSurroundingText(1, 0)
        }
        TypedEvents.onTypedListener.invoke()
    }

    /** These always behave like a system key (they end a sentence). */
    val alwaysSystemKeys: Set<String> = setOf("?", "⸮", "!")

    fun handle(host: KeyboardHost, ic: InputConnection, key: String, isSystemKey: Boolean) {
        TypingBench.count("handleKeyPress")
        val ctx = host.ctx
        val writingSystem = host.currentWritingSystem
        val isSys = isSystemKey || alwaysSystemKeys.contains(key)
        var toPasteAfter = key.replace("sys", "")

        // Smart punctuation (like Gboard): only a space the keyboard added itself is taken back before punctuation,
        // a space the user typed stays ("Hello !"); "5.12" keeps together; a letter after "7." brings the space back.
        val before = TypingBench.measure("getTextBefore") { host.textBefore(30) } ?: ""
        val first = toPasteAfter.firstOrNull()
        val isPunctuation = first != null && ".,!?⸮⹁·;:".indexOf(first) >= 0
        var afterDigit = false
        var tookBackSpace = false
        var autoSpaced = false
        if (isPunctuation) {
            if (TypingRules.ownsTrailingSpace(before)) {
                val beforeSpace = before.dropLast(1).lastOrNull()
                if (beforeSpace != null && !beforeSpace.isWhitespace() && beforeSpace != '⁚') { ic.deleteSurroundingText(1, 0); tookBackSpace = true }
            } else if (isSys && (first == '.' || first == ',' || first == '·' || first == '⹁') && before.lastOrNull()?.let { it in '0'..'9' } == true) {
                afterDigit = true
                toPasteAfter = first.toString()
            }
        } else if (!isSys && first != null && first.isLetter() && before.length >= 2 &&
            before.last() in ".,·⹁" && before[before.length - 2] in '0'..'9') {
            ic.commitText(" ", 1)
        }

        // A space or punctuation ends the word being typed: it counts as used once more.
        if (writingSystem != WritingSystem.Bitik && TypingRules.canSuggest() && toPasteAfter.firstOrNull()?.isLetter() == false) {
            // Only a piece made of letters alone counts ("abc123", "me@mail.com" or "don't" never do).
            val token = onKeyPressed.text_Original.split(Regex("\\s+")).lastOrNull().orEmpty()
            if (token.length >= 2 && token.all { it.isLetter() }) {
                com.shoktuk.shoktukkeyboard.suggestions.SuggestionWorker.background { com.shoktuk.shoktukkeyboard.suggestions.WordSuggestionEngine.learnTyped(token) }
            }
        }

        val transcriber = host.bitikTranscriber
        if (writingSystem == WritingSystem.Bitik && host.autoReadBitik && isSys && transcriber != null) {
            // Auto reading: the finished Bitik word is replaced by its Latin / Cyrillic reading, the Bitik punctuation by the usual one.
            val raw = LastWord.readBitik(ic, transcriber)
            val reading = BitikSuggestionStrip.readingText(ctx, onKeyPressed.InputText_Transcribed, onKeyPressed.text_Original.dropLast(raw.length))
            toPasteAfter = toPasteAfter.replace("⁚", " ").replace("⸮", "?").replace("·", ".").replace("⹁", ",").replace("  ", " ")
            TypingRules.replaceWord(ic, raw.length, reading + toPasteAfter)
        } else if (host.autoWriteBitik && isSys && writingSystem != WritingSystem.Bitik) {
            toPasteAfter = toPasteAfter.replace("  ", " ").replace("?", "⸮ ").replace("!", "! ").let { if (afterDigit) it else it.replace(".", "·").replace(",", "⹁") }

            if (toPasteAfter == " ") {
                toPasteAfter = when (ctx.wordSeparator) {
                    WordSeparator.NoSpace -> "⁚"
                    WordSeparator.SpaceBefore -> "⁚ "
                    WordSeparator.ArroundSpace -> " ⁚ "
                    WordSeparator.Off -> " "
                }
            }

            TypingRules.replaceWord(ic, onKeyPressed.inputText_LastWord.length, onKeyPressed.InputText_Transcribed + toPasteAfter)
        } else {
            // "!" and "?" from the symbols page end a sentence like the dot key does, so a space follows (not after a space, nor in e-mail/URL/password fields).
            var out = if (afterDigit) toPasteAfter else key
            if (out.length == 1 && out[0] in "!?⸮" && TypingRules.fieldAllowsSuggestions) {
                val prev = (if (tookBackSpace) before.dropLast(1) else before).lastOrNull()
                if (prev != null && !prev.isWhitespace() && prev != '⁚') { out += " "; autoSpaced = true }
            }
            if (writingSystem == WritingSystem.Bitik) {
                TypingBench.measure("commitText") { ic.commitText(out, 1) }
            } else {
                // Shift goes off before the text goes in: a field in this process reports the change from inside commitText, and auto-capital may switch shift on again from there.
                if (host.isCaps) {
                    host.isCaps = false
                    TypingBench.measure("applyKeyboard") { host.applyKeyboard() }
                }
                TypingBench.measure("commitText") { ic.commitText(out, 1) }
            }

            TypingBench.measure("typedEvents") { TypedEvents.onTypedListener.invoke() }
        }

        if (isPunctuation && (autoSpaced || (isSys && toPasteAfter.endsWith(" ")))) TypingRules.markAutoSpace(ic)
    }

    /** The key sound and tap (each gated by its own setting inside Haptics). */
    fun feedback(host: KeyboardHost) {
        try {
            val view = host.feedbackView() ?: return
            TypingBench.measure("haptics") { Haptics.perform(view, HapticFeedbackConstants.KEYBOARD_TAP) }
        } catch (e: Exception) {
            print(e.message)
        }
    }
}
