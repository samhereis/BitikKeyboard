package com.shoktuk.shoktukkeyboard.store

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardRuntime
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.writingSystem
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

/**
 * Debug only. Forces the keyboard's writing system, so each script can be compared on an emulator without tapping through the app:
 * `am start -n <pkg>/.store.DebugScriptActivity --es script latin` (bitik, latin, arabic, kiril, mongol). It saves the setting and
 * sets the running keyboards' value (both keyboards live in this process), then closes at once.
 */
class DebugScriptActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val wanted = intent?.getStringExtra("script")?.lowercase()
        WritingSystem.values().firstOrNull { it.id.lowercase() == wanted || it.name.lowercase() == wanted }?.let {
            writingSystem = it
            KeyboardRuntime.writingSystem = it
        }
        finish()
    }
}
