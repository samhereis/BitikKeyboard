package com.shoktuk.shoktukkeyboard.keyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * True while a finger drags the cursor from the space bar or an enter key. Like the old keyboard, every label on the keyboard fades out
 * and the keys that move the cursor show a drag icon, so the user sees that the keyboard has become a trackpad.
 */
object CursorDrag {
    var active by mutableStateOf(false)

    /** True for the moment a picture of the label-less keyboard is taken for the resize screen (no drag icons then). */
    var snapshot by mutableStateOf(false)

    /** Labels (key faces, hints, the top bar) are hidden in both cases. */
    val labelsHidden: Boolean get() = active || snapshot
}
