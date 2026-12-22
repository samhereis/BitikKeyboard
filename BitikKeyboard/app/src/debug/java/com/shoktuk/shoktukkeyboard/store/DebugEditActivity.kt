package com.shoktuk.shoktukkeyboard.store

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.widget.EditText

/** Debug only: one plain, focused text field (in its own process, see the manifest) to type into while measuring the keyboard. */
class DebugEditActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val field = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            isSingleLine = false
            setPadding(48, 200, 48, 48)
            requestFocus()
        }
        setContentView(field)
    }
}
