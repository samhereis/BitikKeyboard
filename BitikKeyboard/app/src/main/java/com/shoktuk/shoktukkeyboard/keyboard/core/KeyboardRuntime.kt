package com.shoktuk.shoktukkeyboard.keyboard.core

import android.content.Context
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

/**
 * What shared code (theme, layout loading) needs to know about the running keyboard, without caring which implementation
 * (old View service or Compose service) is running. Both services publish into it.
 */
object KeyboardRuntime {
    lateinit var context: Context

    @Volatile
    var writingSystem: WritingSystem = WritingSystem.Bitik
}
