package com.shoktuk.shoktukkeyboard.keyboard.core

import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.autoCapitalize
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

/** Latin and Cyrillic keyboards: lets the shift key follow [TypingRules.wantsCapital] (setting on, field takes normal text). */
class AutoCaps(private val host: KeyboardHost) {
    /** The shift key is on because of auto-capitalization (so it can go off again when the sentence start is gone). */
    private var autoCapped = false
    private var lastCapWanted = false
    private var lastCapContext = ""

    /** Forget what was decided (new field, back from another page, the keyboard was reset). */
    fun reset() {
        lastCapWanted = false
        autoCapped = false
    }

    /** Acts only when the wish changes. */
    fun refresh() {
        if (host.isDeleteHeld) return
        val ws = host.currentWritingSystem
        var wanted = false
        var ctx = ""
        if (host.ctx.autoCapitalize && (ws == WritingSystem.Latin || ws == WritingSystem.Kiril) &&
            TypingRules.fieldAllowsSuggestions && host.isLettersPage
        ) {
            val before = host.inputConnection?.getTextBeforeCursor(100, 0)?.toString() ?: return
            ctx = before
            wanted = TypingRules.wantsCapital(before)
        }
        // The text changed and a capital is wanted but shift is off (e.g. everything was erased after a stale read): switch it on again.
        val stale = wanted && lastCapWanted && !host.isCaps && ctx != lastCapContext
        lastCapContext = ctx
        if (wanted == lastCapWanted && !stale) return
        lastCapWanted = wanted
        if (wanted) {
            if (!host.isCaps) { host.isCaps = true; autoCapped = true; host.applyKeyboard() }
        } else if (autoCapped) {
            autoCapped = false
            if (host.isCaps) { host.isCaps = false; host.applyKeyboard() }
        }
    }
}
