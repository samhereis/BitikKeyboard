package com.shoktuk.shoktukkeyboard.keyboard

import JSTranscriber
import JSTranscriber_Alphabet
import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputConnection
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import com.shoktuk.shoktukkeyboard.keyboard.core.KeyboardRuntime
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.InputText_Transcribed
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.InputText_Transcribed_Alt
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.inputText_LastWord
import com.shoktuk.shoktukkeyboard.keyboard.onKeyPressed.text_Original
import com.shoktuk.shoktukkeyboard.project.data.AJ_Letter_Variant
import com.shoktuk.shoktukkeyboard.project.data.BitikVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.ajVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.angVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikDialect
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.suggestionTranscription
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.suggestionTranscriptionScript
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.wordSeparator
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.project.data.WordSeparator
import com.shoktuk.shoktukkeyboard.suggestions.SuggestionViews
import com.shoktuk.shoktukkeyboard.suggestions.SuggestionWorker
import com.shoktuk.shoktukkeyboard.suggestions.WordSuggestionEngine
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme

/** Every Latin spelling each Bitik glyph can have, read from the transcription file of the current variant. */
object BitikReadings {
    private var file = ""
    private var table: Map<String, List<String>> = emptyMap()
    private val entry = Regex("""new TranscriptionEntry\("([^"]+)",\s*"([^"]*)",\s*CharacterType\.\w+(?:,\s*"([^"]*)")?\)""")

    /** On the Modern keyboard 𐰩 is the U key (the tables list it as NÇ) and 𐰆 is only O (the tables give U / O). */
    fun forVariant(source: String, ctx: Context): String =
        if (ctx.keyboardVariant != BitikVariant.SAMAGAN) source
        else source
            .replace("""new TranscriptionEntry("𐰩", "NÇ", CharacterType.Character),""", """new TranscriptionEntry("𐰩", "U", CharacterType.HardVowel),""")
            .replace("""new TranscriptionEntry("𐰆", "U", CharacterType.HardVowel, "O"),""", """new TranscriptionEntry("𐰆", "O", CharacterType.HardVowel),""")

    /** Cyrillic letter for each capital the transcription tables use as a Latin letter. */
    private val cyrillicOf = mapOf(
        'A' to 'а', 'B' to 'б', 'D' to 'д', 'E' to 'е', 'G' to 'г', 'Ğ' to 'г', 'I' to 'ы', 'İ' to 'и', 'J' to 'ж',
        'K' to 'к', 'Q' to 'к', 'L' to 'л', 'M' to 'м', 'N' to 'н', 'Ñ' to 'ң', 'O' to 'о', 'Ö' to 'ө', 'P' to 'п',
        'R' to 'р', 'S' to 'с', 'Ş' to 'ш', 'T' to 'т', 'U' to 'у', 'Ü' to 'ү', 'Y' to 'й', 'Z' to 'з', 'Ç' to 'ч',
    )

    /** The transcriber's capital Latin letters as Cyrillic (letters without a Cyrillic reading stay as they are). */
    fun toCyrillic(latin: CharSequence): String {
        val tr = java.util.Locale.forLanguageTag("tr")
        return latin.map { c -> cyrillicOf[c.toString().uppercase(tr).first()] ?: c }.joinToString("")
    }

    /** Every Cyrillic spelling [glyph] can have, read from the transcription file of the current variant. */
    fun of(ctx: Context, glyph: String): List<String> {
        val name = if (ctx.keyboardVariant == BitikVariant.CLASSIC) "transcriber_old.js" else "transcriber_modern.js"
        val swapsAJ = ctx.keyboardVariant != BitikVariant.CLASSIC && ctx.ajVariant == AJ_Letter_Variant.Jaa
        val tableKey = name + ctx.keyboardVariant.name + swapsAJ
        if (tableKey != file) {
            file = tableKey
            val map = HashMap<String, MutableList<String>>()
            try {
                val source = forVariant(ctx.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }, ctx)
                for (m in entry.findAll(source)) {
                    val key = m.groupValues[1]
                    for (g in 2..3) {
                        val text = m.groupValues[g]
                        if (text.isEmpty()) continue
                        // Capitals are the letters; a lowercase "a"/"e" in front only hints at an implied vowel.
                        val reading = text.mapNotNull { cyrillicOf[it] }.joinToString("")
                        if (reading.isNotEmpty()) { val list = map.getOrPut(key) { ArrayList() }; if (!list.contains(reading)) list.add(reading) }
                    }
                }
            } catch (_: java.io.IOException) {
            }
            // On the Modern keyboard every key means one thing (its first reading, except 𐰱 which is чы or чи); 𐰆 is only "о".
            if (ctx.keyboardVariant == BitikVariant.SAMAGAN) {
                for (k in map.keys.toList()) map[k] = map[k]!!.take(1).toMutableList()
                map["𐰆"] = mutableListOf("о")
                map["𐰱"] = mutableListOf("чы", "чи")
            }
            // With the "ай" setting 𐰖 is the ж tamga and 𐰗 the й one (as in the Bitik spelling of words).
            if (swapsAJ) { map["𐰖"] = mutableListOf("ж"); map["𐰗"] = mutableListOf("й") }
            table = map
        }
        return table[glyph].orEmpty()
    }
}

/**
 * The suggestion strip of the Bitik keyboard. The first item is the Latin reading of what is typed (the old read-out,
 * each letter with its other reading above); after it come cards with the Bitik word and its Latin spelling below.
 */
object BitikSuggestionStrip {
    /** The shared runtime context, so the strip also works under the Compose keyboard (which is not a MyKeyboardService). */
    private val context: Context get() = KeyboardRuntime.context

    /** Called with true when the strip is empty (the top row's own buttons show) and false when it has cards. The old top row hides its buttons; Compose sets this. */
    var onEmptyChanged: (Boolean) -> Unit = { TopRowParts.showSideButtons(it) }
    private var alphabetTranscriber: JSTranscriber_Alphabet? = null
    private var alphabetKey = ""

    /** What the transcriber read, in the script the suggestions are spelled in (Latin, or Cyrillic). */
    fun inScript(ctx: Context, latin: CharSequence): String =
        if (ctx.suggestionTranscriptionScript == "kiril") BitikReadings.toCyrillic(latin) else latin.toString()

    /** The reading as plain text to put in the field: lower case, capital only at the start of a sentence ([before] is the text in front of the word). */
    fun readingText(ctx: Context, latin: CharSequence, before: String): String {
        val tr = java.util.Locale.forLanguageTag("tr")
        val text = inScript(ctx, latin).lowercase(tr)
        val last = before.lastOrNull { !it.isWhitespace() || it == '\n' }
        val startsSentence = last == null || last == '\n' || last in ".!?⸮·"
        return if (startsSentence && text.isNotEmpty()) text.substring(0, 1).uppercase(tr) + text.substring(1) else text
    }

    fun separator(): String = when (context.wordSeparator) {
        WordSeparator.NoSpace -> "⁚"
        WordSeparator.SpaceBefore -> "⁚ "
        WordSeparator.ArroundSpace -> " ⁚ "
        WordSeparator.Off -> " "
    }

    /** The Bitik spelling of a Cyrillic word as the keyboard writes it. Call on the suggestion thread only (QuickJS). */
    fun bitikSpelling(ctx: Context, cyrillic: String): String {
        val transcriber = alphabetTranscriber?.takeIf { alphabetKey == alphabetKeyNow(ctx) }
            ?: JSTranscriber_Alphabet(ctx).also { alphabetTranscriber = it; alphabetKey = alphabetKeyNow(ctx) }
        return TranscriptionProccessor().processTranscription_alphabet(transcriber.getTranscription(cyrillic).orEmpty().ifEmpty { cyrillic }, ctx)
    }

    /** A container for the strip; [update] fills it. */
    fun createContainer(service: android.inputmethodservice.InputMethodService, buttonHeight: Int): FrameLayout = FrameLayout(service).apply {
        clipChildren = false
        clipToPadding = false
        layoutParams = LinearLayout.LayoutParams(0, buttonHeight, 1f).apply {
            marginStart = MyKeyboardService.buttonMargin
            marginEnd = MyKeyboardService.buttonMargin
        }
    }

    fun update(ic: InputConnection?, transcriber: JSTranscriber, container: FrameLayout) {
        val zh: String; val ch: String; val ng: String; val o: String
        with(com.shoktuk.shoktukkeyboard.project.data.SettingsManager) { zh = context.latinZH.id; ch = context.latinCH.id; ng = context.latinNG.id; o = context.latinO.id }

        SuggestionWorker.cancel()
        val raw = LastWord.readBitik(ic, transcriber)

        if (text_Original.isEmpty() || inputText_LastWord.isEmpty() || !MyKeyboardService.canSuggest()) {
            container.removeAllViews()
            onEmptyChanged(true)
            return
        }

        val height = (if (container.layoutParams.height > 0) container.layoutParams.height else container.height).coerceAtLeast(1)
        val cardHeight = (height * 0.94f).toInt()
        val sp = KeyboardTheme.getSystemButtonStyle(container.context).textSizeSp

        val glyphs = ArrayList<String>()
        var i = 0
        while (i < raw.length) {
            val cp = raw.codePointAt(i)
            glyphs.add(String(Character.toChars(cp)))
            i += Character.charCount(cp)
        }
        val ctx = context
        val typed = InputText_Transcribed
        val typedAlt = InputText_Transcribed_Alt
        val showTranscription = ctx.suggestionTranscription(WritingSystem.Bitik)
        val showLiteral = with(com.shoktuk.shoktukkeyboard.project.data.SettingsManager) { ctx.textTranscription } == com.shoktuk.shoktukkeyboard.project.data.TextTranscription.On
        val cyrillicBelow = ctx.suggestionTranscriptionScript == "kiril"
        // The search and the Bitik spelling of each word run on the suggestion thread. The strip is rebuilt in one go when
        // they are done, so what is on screen (and the side buttons) stay as they are meanwhile instead of flashing empty.
        SuggestionWorker.submit({
            WordSuggestionEngine.configure(ctx, cyrillic = true, zh = zh, ch = ch, ng = ng, o = o)
            val readings = glyphs.map { BitikReadings.of(ctx, it) }
            if (readings.isEmpty() || readings.any { it.isEmpty() }) return@submit emptyList()
            val words = WordSuggestionEngine.bitikCompletions(readings, 12)
            // The alphabet transcriber (QuickJS) is created and used on this thread only.
            val transcriberAlphabet = alphabetTranscriber?.takeIf { alphabetKey == alphabetKeyNow(ctx) }
                ?: JSTranscriber_Alphabet(ctx).also { alphabetTranscriber = it; alphabetKey = alphabetKeyNow(ctx) }
            words.map { w ->
                w to TranscriptionProccessor().processTranscription_alphabet(transcriberAlphabet.getTranscription(w.cyr).orEmpty().ifEmpty { w.cyr }, ctx)
            }
        }) { cards ->
            val strip = SuggestionViews.beginStrip(container)

            // 1. The literal Latin reading, as the old read-out showed it: each letter with its other reading above.
            // It is the "text transcription" setting's read-out, so it goes away when that setting is off.
            if (showLiteral) {
                // The Bitik letters have no э, я, ю, ё: when a suggestion is this very word spelled with them, the reading says so (Cyrillic only).
                val words = if (cyrillicBelow) cards.map { it.first.cyr } else emptyList()
                val (shown, shownAlt) = withCyrillicLetters(inScript(ctx, typed), inScript(ctx, typedAlt), words)
                val literal = literalView(container.context, shown, shownAlt, sp, cardHeight)
                // What is typed, read in the suggestions' script: tapping it replaces the Bitik word with that reading.
                strip.addCard(cardHeight, literal) {
                    val reading = readingText(ctx, typed, text_Original.dropLast(raw.length))
                    MyKeyboardService.replaceWord(ic, raw.length, withCyrillicLetters(reading, reading, words).first)
                }
            }

            // 2. Cards: the Bitik word with its Latin spelling below.
            for ((w, bitik) in cards) {
                strip.addWord(cardHeight, bitik, bitik = true, transcription = if (showTranscription) (if (cyrillicBelow) w.cyr else w.latin) else null, onHold = { second ->
                    com.shoktuk.shoktukkeyboard.suggestions.LearnedWords.learn(w.cyr)
                    MyKeyboardService.replaceWord(ic, raw.length, second + separator(), autoSpace = true)
                }) { com.shoktuk.shoktukkeyboard.suggestions.LearnedWords.learn(w.cyr); MyKeyboardService.replaceWord(ic, raw.length, bitik + separator(), autoSpace = true) }
            }
            onEmptyChanged(strip.row.childCount == 0)
        }
    }

    /**
     * Bitik has no letters of its own for э, я, ю, ё (and ц): the reading says е, йа, йу, йо (тс). When the word list has the
     * very word spelled with those letters (the best-ranked spelling that fits wins, the plain reading included), the reading takes that spelling; [alt] (the
     * other reading of each letter, same length as [main]) follows, a merged pair showing as the one letter.
     */
    fun withCyrillicLetters(mainIn: String, altIn: String, words: List<String>): Pair<String, String> {
        // The transcriber puts invisible direction marks around Bitik text; they are no letters.
        fun plain(t: String) = t.filter { Character.getType(it) != Character.FORMAT.toInt() }
        val main = if (mainIn.length == altIn.length) mainIn.filterIndexed { i, c -> Character.getType(c) != Character.FORMAT.toInt() && Character.getType(altIn[i]) != Character.FORMAT.toInt() } else plain(mainIn)
        val alt = if (mainIn.length == altIn.length) altIn.filterIndexed { i, c -> Character.getType(c) != Character.FORMAT.toInt() && Character.getType(mainIn[i]) != Character.FORMAT.toInt() } else plain(altIn)
        val lower = main.lowercase()
        if (words.isEmpty() || alt.length != main.length) return main to alt
        for (w in words) {
            val out = StringBuilder(); val outAlt = StringBuilder()
            var i = 0; var ok = true
            for (c in w) {
                val take = when {
                    c == 'э' && lower.getOrNull(i) == 'е' -> 1
                    (c == 'я' || c == 'ю' || c == 'ё') && lower.getOrNull(i) == 'й' && lower.getOrNull(i + 1) == (when (c) { 'я' -> 'а'; 'ю' -> 'у'; else -> 'о' }) -> 2
                    c == 'ц' && lower.getOrNull(i) == 'т' && lower.getOrNull(i + 1) == 'с' -> 2
                    lower.getOrNull(i) == c -> 0
                    else -> { ok = false; break }
                }
                if (take == 0) { out.append(main[i]); outAlt.append(alt[i]); i++ }
                else {
                    val letter = if (main[i].isUpperCase()) c.uppercaseChar() else c
                    out.append(letter); outAlt.append(letter); i += take
                }
            }
            if (ok && i == lower.length) return out.toString() to outAlt.toString()
        }
        return main to alt
    }

    /** The literal Latin reading of what is typed: each letter at the main size, or, when it has another reading, both at half size in two floors (as iOS's TwoFloorText). */
    @Suppress("UNUSED_PARAMETER")
    fun literalView(ctx: Context, typed: CharSequence, typedAlt: CharSequence, sp: Float, heightPx: Int): LinearLayout {
        val size = SuggestionViews.mainPx(ctx)
        val half = size / 2f
        val literal = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        // The transcriber spells everything in capitals; only the first letter of the word stays one. Turkic casing keeps ı and İ right.
        val tr = java.util.Locale.forLanguageTag("tr")
        fun shown(letter: Char, index: Int): Char = (if (index == 0) letter.toString().uppercase(tr) else letter.toString().lowercase(tr)).first()
        typed.forEachIndexed { rawIndex, rawBase ->
            val index = rawIndex
            val base = shown(rawBase, index)
            val alt = typedAlt.getOrNull(index)?.let { shown(it, index) }
            if (alt != null && alt != base) {
                literal.addView(LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    addView(SuggestionViews.text(ctx, alt.toString(), half, bitik = true))
                    addView(SuggestionViews.text(ctx, base.toString(), half, bitik = true),
                        LinearLayout.LayoutParams(-2, -2).apply { topMargin = (-0.32f * half).toInt() })
                })
            } else literal.addView(SuggestionViews.text(ctx, base.toString(), size, bitik = true))
        }
        return literal
    }

    // The alphabet file is patched per variant, dialect and ang setting, so a changed setting needs a new transcriber.
    private fun alphabetKeyNow(ctx: Context) = "${ctx.keyboardVariant}${ctx.bitikDialect}${ctx.angVariant}"
}
