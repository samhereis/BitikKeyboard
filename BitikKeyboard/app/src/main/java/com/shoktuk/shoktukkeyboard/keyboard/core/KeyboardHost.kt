package com.shoktuk.shoktukkeyboard.keyboard.core

import JSTranscriber
import android.content.Context
import android.view.View
import android.view.inputmethod.InputConnection
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

/**
 * What the shared typing logic needs from a keyboard implementation. The old View service and the Compose service both
 * implement it, so the same [KeyPressHandler] and [AutoCaps] drive both and their behaviour cannot drift apart.
 */
interface KeyboardHost {
    /** The service, for settings and system services. */
    val ctx: Context
    val inputConnection: InputConnection?
    val currentWritingSystem: WritingSystem

    /** Shift state. Setting it only records it; call [applyKeyboard] to redraw. */
    var isCaps: Boolean

    /** True while the letters page is shown (auto-capitalization only acts there). */
    val isLettersPage: Boolean

    /** Alphabet keyboards: replace each finished word by its Bitik reading. */
    val autoWriteBitik: Boolean

    /** Bitik keyboard: replace each finished Bitik word by its Latin / Cyrillic reading. */
    val autoReadBitik: Boolean

    /** The transcriber of the Bitik row in use, or null when none is on screen. */
    val bitikTranscriber: JSTranscriber?

    /** Backspace is being held (auto-capital must not fight the repeat). */
    val isDeleteHeld: Boolean

    /** A view to play the key sound / haptic on, or null. */
    fun feedbackView(): View?

    /** Redraws the keyboard after [isCaps] changed. */
    fun applyKeyboard()

    /** Up to [n] characters before the cursor. Each read waits for the app that owns the field, so an implementation may share one read between steps. */
    fun textBefore(n: Int): String? = inputConnection?.getTextBeforeCursor(n, 0)?.toString()
}
