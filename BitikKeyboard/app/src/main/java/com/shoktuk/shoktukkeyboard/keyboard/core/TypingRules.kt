package com.shoktuk.shoktukkeyboard.keyboard.core

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.shoktuk.shoktukkeyboard.keyboard.TypedEvents

/**
 * View-free text rules shared by every keyboard implementation (the old View service and the Compose one):
 * what the field allows, where a sentence starts, and THE way a typed word is replaced.
 */
object TypingRules {
    /** False while the field is a password, e-mail, web address, number or other field where suggestions must not show or be learned. */
    @Volatile
    var fieldAllowsSuggestions: Boolean = true

    fun canSuggest(): Boolean = fieldAllowsSuggestions

    /** True when the next letter starts a text or a sentence: nothing typed yet, a new line, or a sentence end followed by a space. */
    fun wantsCapital(before: String): Boolean {
        var sawSpace = false
        for (ch in before.reversed()) {
            if (ch == '\n') return true
            if (ch.isWhitespace()) { sawSpace = true; continue }
            return sawSpace && ".!?⸮…".indexOf(ch) >= 0
        }
        return true
    }

    /** The tail of the text after the keyboard added a trailing space itself; a space the user typed never matches it. */
    private var autoSpaceTail: String? = null

    fun markAutoSpace(ic: InputConnection?) {
        val before = ic?.getTextBeforeCursor(30, 0)?.toString() ?: ""
        autoSpaceTail = if (before.endsWith(" ")) before else null
    }

    fun ownsTrailingSpace(before: String): Boolean {
        val tail = autoSpaceTail ?: return false
        return before.endsWith(" ") && before.takeLast(30) == tail
    }

    /** At most [wanted] units, and never more than the word (letters, Bitik glyphs) really before the cursor. */
    fun safeWordLength(ic: InputConnection, wanted: Int): Int {
        val before = ic.getTextBeforeCursor(wanted, 0)?.toString() ?: return 0
        var n = 0
        for (c in before.reversed()) {
            if (c.isLetter() || Character.isSurrogate(c) || Character.getType(c) == Character.NON_SPACING_MARK.toInt()) n++ else break
        }
        return n
    }

    /**
     * THE way a typed word is replaced (a suggestion, the Bitik reading, the read-out): deletes the last [typedLength] units of the
     * word before the cursor (never more than the word really there), commits [text], optionally marks the space after it as the
     * keyboard's own ([autoSpace]), and refreshes the bar.
     */
    fun replaceWord(ic: InputConnection?, typedLength: Int, text: String, autoSpace: Boolean = false) {
        ic ?: return
        try {
            ic.beginBatchEdit()
            if (typedLength > 0) ic.deleteSurroundingText(safeWordLength(ic, typedLength), 0)
            ic.commitText(text, 1)
        } catch (_: Exception) {
        } finally {
            ic.endBatchEdit()
        }
        if (autoSpace) markAutoSpace(ic)
        TypedEvents.onTypedListener.invoke()
    }

    fun allowsSuggestions(info: EditorInfo?): Boolean {
        val type = info?.inputType ?: return true
        if (type == 0) return true
        if (type and android.text.InputType.TYPE_MASK_CLASS != android.text.InputType.TYPE_CLASS_TEXT) return false
        if (type and android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS != 0) return false
        return when (type and android.text.InputType.TYPE_MASK_VARIATION) {
            android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD, android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD, android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            android.text.InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS, android.text.InputType.TYPE_TEXT_VARIATION_URI -> false
            else -> true
        }
    }
}
