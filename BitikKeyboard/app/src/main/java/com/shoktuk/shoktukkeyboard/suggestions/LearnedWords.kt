package com.shoktuk.shoktukkeyboard.suggestions

import android.content.Context
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.personalizeT9
import com.shoktuk.shoktukkeyboard.bench.TypingBench
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * The words the user writes and how many times, for "Personalize T9". Every word is kept in Cyrillic whatever script it was
 * typed in, so one list serves every keyboard. It lives on the device only (a small file in the app's private storage).
 */
object LearnedWords {
    private const val FILE = "learned_words.tsv"
    private var appContext: Context? = null
    private var counts: ConcurrentHashMap<String, Int>? = null
    @Volatile private var saveScheduled = false
    /** The list in memory differs from the file; only then is it written. */
    @Volatile private var unsaved = false
    private val saver = Executors.newSingleThreadScheduledExecutor()

    /** Words used twice or more (the ones offered as completions), in the order they got there. */
    private val frequent = ArrayList<String>()
    private var epoch = 0

    /** What an index of the [frequent] words lacks: [words] to add, after emptying it first when [restart]. */
    class Changes(val epoch: Int, val read: Int, val restart: Boolean, val words: List<String>)

    /** The words that became frequent since a reader took [read] of them in [knownEpoch], so it never has to walk the whole list. */
    @Synchronized
    fun changes(knownEpoch: Int, read: Int): Changes {
        load()
        val restart = knownEpoch != epoch
        val from = if (restart) 0 else read
        val words = if (from >= frequent.size) emptyList() else ArrayList(frequent.subList(from, frequent.size))
        return Changes(epoch, frequent.size, restart, words)
    }

    /** The list was replaced or lost words: readers build their index again. */
    private fun relist() {
        frequent.clear()
        counts?.forEach { (word, count) -> if (count >= 2) frequent.add(word) }
        epoch++
    }

    /** Bumped on every change, for caches built from the list. */
    var version = 0
        private set

    fun attach(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    private fun isEnabled(): Boolean = appContext?.personalizeT9 ?: false

    @Synchronized
    private fun load(): ConcurrentHashMap<String, Int> {
        counts?.let { return it }
        val map = ConcurrentHashMap<String, Int>()
        appContext?.let { ctx ->
            try {
                val file = File(ctx.filesDir, FILE)
                if (file.exists()) file.forEachLine { line ->
                    val tab = line.indexOf('\t')
                    if (tab > 0 && normalized(line.substring(0, tab)) != null) line.substring(tab + 1).toIntOrNull()?.let { map[line.substring(0, tab)] = it }
                }
            } catch (_: Exception) {
            }
        }
        counts = map
        relist()
        return map
    }

    /**
     * A word as it is stored: lower case Cyrillic letters only, at least two. Anything with a digit, symbol, hyphen or
     * apostrophe (passwords, e-mails, codes, compound or abbreviated forms) is never stored.
     */
    fun normalized(word: String): String? {
        val w = word.lowercase()
        return if (w.length in 2..40 && w.all { it in 'а'..'ӿ' && it.isLetter() }) w else null
    }

    /** Counts one more use of a word (its Cyrillic spelling). */
    @Synchronized
    fun learn(cyrillic: String) {
        if (!isEnabled()) return
        val w = normalized(cyrillic) ?: return
        val map = load()
        val used = (map[w] ?: 0) + 1
        map[w] = used
        if (used == 2) frequent.add(w)
        version++
        unsaved = true
        scheduleSave()
    }

    /** Every learned word with its count; empty while Personalize T9 is off. */
    fun snapshot(): Map<String, Int> = if (isEnabled()) load() else emptyMap()

    /** The whole list, also while Personalize T9 is off (for the page that shows it). */
    fun all(context: Context): Map<String, Int> {
        attach(context)
        return load()
    }

    /** Forgets one word. */
    fun remove(context: Context, word: String) {
        attach(context)
        if (load().remove(word) != null) { synchronized(this) { relist() }; version++; unsaved = true; scheduleSave() }
    }

    /** Forgets everything, in memory and on disk. */
    fun clear(context: Context) {
        attach(context)
        synchronized(this) { counts = ConcurrentHashMap(); relist() }
        version++
        unsaved = false
        try { File(context.filesDir, FILE).delete() } catch (_: Exception) {}
    }

    private fun scheduleSave() {
        if (saveScheduled) return
        saveScheduled = true
        // Written on its own thread a few seconds later, so neither typing nor a lookup waits for the disk.
        // A long list costs more to write, so it is written less often (and always when the keyboard goes away).
        saver.schedule({ flush() }, if ((counts?.size ?: 0) > 20_000) 30 else 3, TimeUnit.SECONDS)
    }

    /** Writes the list to disk now (also when the keyboard goes away). */
    fun flush() {
        saveScheduled = false
        val ctx = appContext ?: return
        val map = counts ?: return
        if (!unsaved) return
        try {
            TypingBench.measure("learned flush (${map.size} words)") {
                synchronized(saver) {  // the timer and the keyboard going away may save at once
                    unsaved = false
                    val part = File(ctx.filesDir, "$FILE.part")
                    part.bufferedWriter().use { out -> for ((word, count) in map) { out.write(word); out.write("\t"); out.write(count.toString()); out.write("\n") } }
                    if (!part.renameTo(File(ctx.filesDir, FILE))) unsaved = true
                }
            }
        } catch (_: Exception) {
            unsaved = true
        }
    }
}
