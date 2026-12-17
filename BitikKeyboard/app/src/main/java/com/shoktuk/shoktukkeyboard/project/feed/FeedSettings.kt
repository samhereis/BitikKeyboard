package com.shoktuk.shoktukkeyboard.project.feed

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import Language
import LocalizationManager

/** The Feed's own settings (kept apart from the keyboard's). Changing one updates the screen at once. */
object FeedSettings {
    /** How a Bitik word with a letter that reads two ways is shown when tapped: [TWO_FLOORS] (other reading above the letter) or [BRACKETS] (`[j/y]az`). */
    const val TWO_FLOORS = "twoFloors"
    const val BRACKETS = "brackets"

    /** Which script the Feed's own texts use when the app is in Kyrgyz. */
    const val SCRIPT_LATIN = "latin"
    const val SCRIPT_BITIK = "bitik"

    private const val PREFS = "FeedPrefs"
    private var prefs: android.content.SharedPreferences? = null

    var readingStyle by mutableStateOf(TWO_FLOORS); private set
    var kyrgyzScript by mutableStateOf(SCRIPT_LATIN); private set

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        readingStyle = p.getString("readingStyle", TWO_FLOORS) ?: TWO_FLOORS
        kyrgyzScript = p.getString("kyrgyzScript", SCRIPT_LATIN) ?: SCRIPT_LATIN
    }

    fun chooseReadingStyle(value: String) { readingStyle = value; prefs?.edit { putString("readingStyle", value) } }
    fun chooseKyrgyzScript(value: String) { kyrgyzScript = value; prefs?.edit { putString("kyrgyzScript", value) } }

    /** The Kyrgyz script setting only exists when the app is in Kyrgyz (Latin or Cyrillic). */
    val isKyrgyzApp: Boolean get() = LocalizationManager.currentLanguage.let { it == Language.KY_L || it == Language.KY_K }

    /** The `feed.csv` column to read. */
    val column: String get() {
        val language = LocalizationManager.currentLanguage
        if (isKyrgyzApp) return if (kyrgyzScript == SCRIPT_BITIK) "ky_bitik" else "ky_latin"
        return language.code
    }

    /** True while the Feed's own texts are drawn in Bitik letters. */
    val isBitikInterface: Boolean get() = isKyrgyzApp && kyrgyzScript == SCRIPT_BITIK
}

/** Looks up Feed strings in `assets/localization/feed.csv` (the same file the iPhone app reads). */
object FeedText {
    private var table: Map<String, Map<String, String>>? = null

    private fun load(context: Context): Map<String, Map<String, String>> = table ?: run {
        val rows = context.applicationContext.assets.open("localization/feed.csv").use { csvReader().readAllWithHeader(it) }
        rows.mapNotNull { row -> row["key"]?.let { it to row } }.toMap().also { table = it }
    }

    /** A string in the current language; `%s`/`%d` (the iPhone file writes `%@` for text) are filled from [args]. */
    fun t(context: Context, key: String, vararg args: Any): String {
        // Reading the state makes the calling composable redraw when the language or the script changes.
        val column = FeedSettings.column
        val text = (load(context)[key]?.get(column)?.takeIf { it.isNotEmpty() } ?: key).replace("\\n", "\n").replace("%@", "%s")
        return if (args.isEmpty()) text else runCatching { String.format(text, *args) }.getOrDefault(text)
    }

    fun message(context: Context, error: Throwable): String = when (error) {
        FeedApiError.Offline -> t(context, "offline")
        FeedApiError.RateLimited -> t(context, "rateLimited")
        is FeedApiError.Rejected -> when (error.code) {
            "bad_script" -> t(context, "rule")
            "name_taken" -> t(context, "usernameTaken")
            "bad_username" -> t(context, "nameHint")
            "name_cooldown" -> t(context, "nameCooldown")
            "bad_avatar" -> t(context, "symbolsHint")
            "edit_expired" -> t(context, "editExpired")
            else -> t(context, "failed")
        }
        else -> t(context, "failed")
    }
}
