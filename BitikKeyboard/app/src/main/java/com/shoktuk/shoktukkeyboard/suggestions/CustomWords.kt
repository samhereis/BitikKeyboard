package com.shoktuk.shoktukkeyboard.suggestions

import android.content.Context
import java.io.File

/**
 * The user's own dictionary: words (names, slang, terms) added by hand in settings. They are kept exactly as typed, in
 * any script, and always come first in the suggestions when they start with the typed letters.
 */
object CustomWords {
    private const val FILE = "custom_words.txt"
    private var appContext: Context? = null
    /** Replaced whole on a change, never edited: the suggestion thread may be reading it. */
    @Volatile private var words: List<String>? = null

    /** Bumped on every change, for caches built from the list. */
    var version = 0
        private set

    fun attach(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    @Synchronized
    private fun load(): List<String> {
        words?.let { return it }
        val list = ArrayList<String>()
        try {
            val file = File(appContext?.filesDir ?: return list, FILE)
            if (file.exists()) file.forEachLine { if (normalized(it) != null) list.add(it.trim()) }
        } catch (_: Exception) {
        }
        words = list
        return list
    }

    /** A word as it is stored: 2 to 40 letters, with hyphens or apostrophes inside; anything else is refused. */
    fun normalized(word: String): String? {
        val w = word.trim()
        return if (w.length in 2..40 && w.all { it.isLetter() || it == '-' || it == '\'' } && w.first().isLetter()) w else null
    }

    fun snapshot(): List<String> = load()

    fun all(context: Context): List<String> {
        attach(context)
        return load().sortedBy { it.lowercase() }
    }

    /** Adds a word; false when it is not a valid word or is already there. */
    @Synchronized
    fun add(context: Context, word: String): Boolean {
        attach(context)
        val w = normalized(word) ?: return false
        val list = load()
        if (list.any { it.equals(w, ignoreCase = true) }) return false
        words = list + w
        version++
        save(context)
        return true
    }

    @Synchronized
    fun remove(context: Context, word: String) {
        attach(context)
        val list = load()
        if (word in list) { words = list - word; version++; save(context) }
    }

    private fun save(context: Context) {
        try { File(context.filesDir, FILE).writeText(load().joinToString("\n")) } catch (_: Exception) {}
    }
}
