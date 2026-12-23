package com.shoktuk.shoktukkeyboard.suggestions

import JSTranscriber
import JSTranscriber_Alphabet
import android.content.Context
import com.shoktuk.shoktukkeyboard.keyboard.BitikReadings
import com.shoktuk.shoktukkeyboard.keyboard.TranscriptionProccessor
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.angVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.ajVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bitikDialect
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardVariant
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinCH
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinNG
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinO
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.latinZH

/**
 * Reads a text in any of the four scripts (Bitik, Latin, Arabic, Cyrillic, mixed is fine) and writes it in all of them.
 * Cyrillic is the pivot. It keeps its own transcribers, so it never touches the ones the keyboard is using. Call it off the main thread.
 */
object ScriptConverter {
    /** [latinAlt] and [cyrillicAlt] are the other reading of every letter of the Latin and Cyrillic rows (same length as the row): where one differs, the letter has two readings and both are shown. */
    class Result(
        val bitik: String, val latin: String, val arabic: String, val cyrillic: String, val latinAlt: String = latin, val cyrillicAlt: String = cyrillic,
        /** Only filled by [convertAsTyped] and [bitikNormalized]: each rewritten word's Bitik spelling → the word as it was typed. */
        val rewritten: Map<String, String> = emptyMap(),
    )

    private val tr = java.util.Locale.forLanguageTag("tr")
    private val lock = Any()
    private var key = ""
    private var toLatin: JSTranscriber? = null
    private var toBitik: JSTranscriber_Alphabet? = null
    private var exceptions: HarmonyExceptions? = null

    private fun hasBitik(word: String) = word.codePoints().anyMatch { it in 0x10C00..0x10C4F || it in 0x10F70..0x10F89 }
    private fun isArabicLetter(c: Char) = c in '؀'..'ۿ' || c in 'ݐ'..'ݿ'

    /** QuickJS wants a context created and used on one thread only, so all the work runs on this one. */
    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "ScriptConverter").apply { isDaemon = true } }
    private fun <T> onWorker(block: () -> T): T = worker.submit(java.util.concurrent.Callable { block() }).get()

    fun convert(context: Context, text: String): Result = onWorker { convertOnWorker(context, text) }

    /**
     * For the Test the Keyboard screen: everything stays as typed. Two Latin letters stay two letters ("sh" is not ş, "ng" is not ñ),
     * and a word already rewritten in Bitik is still read from what was typed, looked up in [typed].
     */
    fun convertAsTyped(context: Context, text: String, typed: Map<String, String>): Result = onWorker { convertOnWorker(context, text, typed) }

    /** The same, read with someone else's Bitik settings (a Feed post's author), given as the server stores them ("var=std;ang=1;ay=0"). */
    fun convert(context: Context, text: String, profile: String?): Result {
        if (profile.isNullOrEmpty()) return convert(context, text)
        return onWorker { convertOnWorker(AuthorSettingsContext(context.applicationContext, profile), text) }
    }

    /** Letters, Mongol (U+1800..18AF) and Old Turkic / Bitik (U+10C00..10C4F). Emoji and symbols are none of these and pass through untouched. */
    private fun isScriptText(token: String): Boolean = token.codePoints().anyMatch { cp ->
        if (cp in 0x10C00..0x10C4F) true
        else Character.isLetter(cp) || cp in 0x1800..0x18AF
    }

    private val separatorsOnly = Regex("""[\s\p{P}⁚·]+""")

    private fun convertOnWorker(context: Context, text: String, typed: Map<String, String>? = null): Result = synchronized(lock) {
        val ctx = if (context is AuthorSettingsContext) context else context.applicationContext
        val now = "${ctx.keyboardVariant}|${ctx.bitikDialect}|${ctx.angVariant}|${ctx.ajVariant}|${ctx.latinZH}|${ctx.latinCH}"
        if (now != key) {
            toLatin?.close(); toBitik?.close()
            toLatin = JSTranscriber(ctx); toBitik = JSTranscriber_Alphabet(ctx)
            key = now
        }
        if (exceptions == null) exceptions = HarmonyExceptions.load { path -> try { ctx.assets.open(path) } catch (e: java.io.IOException) { null } }

        val bitik = StringBuilder(); val latin = StringBuilder(); val arabic = StringBuilder(); val cyrillic = StringBuilder()
        val latinAlt = StringBuilder(); val cyrillicAlt = StringBuilder()
        val rewritten = HashMap<String, String>()
        // Word by word, keeping everything between words (spaces, punctuation, new lines) as it is.
        for (shown in Regex("""[^\s\p{P}⁚·]+|[\s\p{P}⁚·]+""").findAll(text).map { it.value }) {
            val token = typed?.get(shown) ?: shown
            if (separatorsOnly.matches(token) || !isScriptText(token)) {
                // The Bitik comma (U+2E41) is drawn by none of the other scripts' fonts: they get the ordinary comma.
                val plain = token.replace('\u2E41', ',')
                bitik.append(token); latin.append(plain); arabic.append(plain); cyrillic.append(plain)
                latinAlt.append(plain); cyrillicAlt.append(plain)
                continue
            }
            val bitikGiven = hasBitik(token)
            val arabicGiven = !bitikGiven && token.any { isArabicLetter(it) }
            val cyrillicGiven = !bitikGiven && !arabicGiven && token.any { it in 'а'..'я' || it in 'А'..'Я' || it in "ёЁңҢөӨүҮ" }
            val cyr = when {
                bitikGiven -> fromBitik(ctx, token)
                arabicGiven -> fromLatin(ctx, fromArabic(token), joinsPairs = typed == null)
                cyrillicGiven -> token
                else -> fromLatin(ctx, token, joinsPairs = typed == null)
            }
            val lat = toLatinText(ctx, cyr)
            val reads = if (bitikGiven) bitikReadings(ctx, token) else null
            if (reads != null && reads.first.length == reads.second.length) {
                // A Bitik word is shown as the transcriber reads it, letter for letter, with each letter's other reading.
                latin.append(reads.first); latinAlt.append(reads.second)
                // Bitik has no э, я, ю, ё: when the word list has this very word spelled with them, that spelling is shown (as on the keyboard).
                val (cm, ca) = com.shoktuk.shoktukkeyboard.keyboard.BitikSuggestionStrip.withCyrillicLetters(
                    plain(BitikReadings.toCyrillic(reads.first)), plain(BitikReadings.toCyrillic(reads.second)), dictionaryWords(ctx, token)
                )
                cyrillic.append(cm); cyrillicAlt.append(ca)
            } else {
                val row = if (typed != null && !bitikGiven && !arabicGiven && !cyrillicGiven) token else lat
                latin.append(row); latinAlt.append(row)
                cyrillic.append(cyr); cyrillicAlt.append(cyr)
            }
            arabic.append(if (typed != null && arabicGiven) token else toArabicText(lat))
            // A word already in the box stays as it is written there.
            val written = if (bitikGiven || token != shown) shown else toBitikText(ctx, cyr)
            bitik.append(written)
            if (!bitikGiven) rewritten[written] = token
        }
        Result(bitik.toString(), latin.toString(), arabic.toString(), cyrillic.toString(), latinAlt.toString(), cyrillicAlt.toString(), rewritten)
    }

    /** Without the invisible direction marks the transcriber puts around Bitik text. */
    private fun plain(text: String) = text.filter { Character.getType(it) != Character.FORMAT.toInt() }

    /** The dictionary words the Bitik glyphs of [word] can stand for (the keyboard's suggestions for it). */
    private fun dictionaryWords(ctx: Context, word: String): List<String> {
        // Direction marks around Bitik text are not letters.
        val glyphs = word.codePoints().toArray().filter { Character.getType(it) != Character.FORMAT.toInt() }.map { String(Character.toChars(it)) }
        if (glyphs.isEmpty() || glyphs.size > 24) return emptyList()
        return try {
            val readings = glyphs.map { BitikReadings.of(ctx, it) }
            if (readings.any { it.isEmpty() }) return emptyList()
            with(com.shoktuk.shoktukkeyboard.project.data.SettingsManager) {
                WordSuggestionEngine.configure(ctx, cyrillic = true, zh = ctx.latinZH.id, ch = ctx.latinCH.id, ng = ctx.latinNG.id, o = ctx.latinO.id)
            }
            WordSuggestionEngine.bitikCompletions(readings, 12).map { it.cyr }
        } catch (e: Exception) { emptyList() }
    }

    /** The text with every finished word (one followed by a space or punctuation) written in Bitik; the word still being typed stays as typed. */
    fun bitikNormalized(context: Context, text: String, typed: Map<String, String>): Pair<String, Map<String, String>> {
        val cut = text.indexOfLast { it.isWhitespace() || (!it.isLetterOrDigit() && it.code < 0xD800 && it !in "-'") }
        if (cut < 0) return text to typed
        val head = convertAsTyped(context, text.substring(0, cut + 1), typed)
        return head.bitik + text.substring(cut + 1) to typed + head.rewritten
    }

    // ------------------------------------------------------------ into Cyrillic

    /** The transcriber's reading of a Bitik word and its alternative reading, in lower case. */
    private fun bitikReadings(ctx: Context, word: String): Pair<String, String>? {
        val prepared = TranscriptionProccessor().processTranscription_bitik(word, ctx)
        val t = toLatin ?: return null
        val main = t.getTranscription(prepared).orEmpty().lowercase(tr)
        val alt = t.getTranscription_Alternative(prepared).orEmpty().lowercase(tr)
        return main to alt.ifEmpty { main }
    }

    private fun fromBitik(ctx: Context, word: String): String {
        val prepared = TranscriptionProccessor().processTranscription_bitik(word, ctx)
        val reading = toLatin?.getTranscription(prepared).orEmpty().ifEmpty { prepared }
        return BitikReadings.toCyrillic(reading.lowercase(tr))
    }

    private val arabicToLatin: Map<Char, Char> = mapOf(
        'ا' to 'a', 'ب' to 'b', 'چ' to 'ç', 'د' to 'd', 'ە' to 'e', 'ف' to 'f', 'گ' to 'g', 'ع' to 'ğ', 'ه' to 'h', 'ى' to 'ı',
        'ئ' to 'i', 'ج' to 'j', 'ك' to 'k', 'ک' to 'k', 'ل' to 'l', 'م' to 'm', 'ن' to 'n', 'ڭ' to 'ñ', 'و' to 'o', 'ۅ' to 'ö',
        'پ' to 'p', 'ق' to 'q', 'ر' to 'r', 'س' to 's', 'ش' to 'ş', 'ت' to 't', 'ۇ' to 'u', 'ۉ' to 'ü', 'ۋ' to 'v', 'ي' to 'y',
        'ی' to 'y', 'ز' to 'z', 'ء' to ' ', 'ٴ' to ' ',
    )

    private fun fromArabic(word: String) = word.map { arabicToLatin[it] ?: it }.joinToString("").replace(" ", "")

    private val latinSingles: Map<Char, String> = mapOf(
        'a' to "а", 'b' to "б", 'c' to "ч", 'ç' to "ч", 'd' to "д", 'e' to "е", 'f' to "ф", 'g' to "г", 'ğ' to "г", 'h' to "х",
        'ı' to "ы", 'i' to "и", 'j' to "ж", 'k' to "к", 'l' to "л", 'm' to "м", 'n' to "н", 'ñ' to "ң", 'ŋ' to "ң", 'o' to "о",
        'ö' to "ө", 'ө' to "ө", 'ɵ' to "ө", 'p' to "п", 'q' to "к", 'r' to "р", 's' to "с", 'ş' to "ш", 't' to "т", 'u' to "у", 'ü' to "ү",
        'v' to "в", 'w' to "в", 'x' to "кс", 'y' to "й", 'z' to "з", '-' to "-",
    )

    /**
     * Latin back into Cyrillic, longest letter first (yo, yu, ya, ts and the two-letter choices of the Latin settings).
     * Without [joinsPairs], two letters never become one other letter (zh, ch, sh, ng).
     */
    private fun fromLatin(ctx: Context, word: String, joinsPairs: Boolean = true): String {
        val multi = ArrayList<Pair<String, String>>().apply {
            add("yo" to "ё"); add("yu" to "ю"); add("ya" to "я"); add("ts" to "ц")
            if (joinsPairs) {
                for ((id, cyr) in listOf(ctx.latinZH.id to "ж", ctx.latinCH.id to "ч", ctx.latinNG.id to "ң", ctx.latinO.id to "ө"))
                    if (id.length > 1) add(id to cyr)
                add("zh" to "ж"); add("ch" to "ч"); add("sh" to "ш"); add("ng" to "ң")
            }
        }.sortedByDescending { it.first.length }
        val lower = word.lowercase(tr)
        val out = StringBuilder()
        var i = 0
        while (i < lower.length) {
            val hit = multi.firstOrNull { lower.startsWith(it.first, i) }
            if (hit != null) { out.append(hit.second); i += hit.first.length; continue }
            out.append(latinSingles[lower[i]] ?: lower[i].toString())
            i++
        }
        return matchCase(word, out.toString())
    }

    private fun matchCase(model: String, text: String): String {
        if (text.isEmpty()) return text
        if (model.length > 1 && model == model.uppercase(tr) && model != model.lowercase(tr)) return text.uppercase(tr)
        if (model.first().isUpperCase()) return text.replaceFirstChar { it.uppercase(tr) }
        return text
    }

    // ------------------------------------------------------------ out of Cyrillic

    private fun table(ctx: Context): Map<Char, String> = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "yo", 'ж' to ctx.latinZH.id, 'з' to "z",
        'и' to "i", 'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'ң' to ctx.latinNG.id, 'о' to "o", 'ө' to ctx.latinO.id,
        'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u", 'ү' to "ü", 'ф' to "f", 'х' to "h", 'ц' to "ts",
        'ч' to ctx.latinCH.id, 'ш' to "ş", 'щ' to "ş", 'ы' to "ı", 'э' to "e", 'ю' to "yu", 'я' to "ya", 'ъ' to "", 'ь' to "",
    )

    private fun toLatinText(ctx: Context, cyr: String): String {
        val lower = cyr.lowercase(tr)
        val hard = exceptions?.hardness(lower) ?: BooleanArray(0)
        val map = table(ctx)
        val sb = StringBuilder()
        var guttural = 0
        for (c in lower) {
            if (c == 'к' || c == 'г') {
                val h = hard.getOrElse(guttural++) { true }
                sb.append(if (c == 'к') (if (h) 'q' else 'k') else (if (h) 'ğ' else 'g'))
            } else sb.append(map[c] ?: c.toString())
        }
        return matchCase(cyr, sb.toString())
    }

    private val arabicLetters = mapOf(
        'a' to 'ا', 'b' to 'ب', 'c' to 'چ', 'ç' to 'چ', 'd' to 'د', 'e' to 'ە', 'f' to 'ف', 'g' to 'گ', 'ğ' to 'ع', 'h' to 'ه',
        'ı' to 'ى', 'i' to 'ئ', 'j' to 'ج', 'k' to 'ك', 'l' to 'ل', 'm' to 'م', 'n' to 'ن', 'ñ' to 'ڭ', 'ŋ' to 'ڭ', 'o' to 'و',
        'ö' to 'ۅ', 'ө' to 'ۅ', 'ɵ' to 'ۅ', 'p' to 'پ', 'q' to 'ق', 'r' to 'ر', 's' to 'س', 'ş' to 'ش', 't' to 'ت', 'u' to 'ۇ', 'ü' to 'ۉ', 'v' to 'ۋ',
        'y' to 'ي', 'z' to 'ز',
    )

    private fun toArabicText(latin: String) = latin.lowercase(tr).map { arabicLetters[it] ?: it }.joinToString("")

    private fun toBitikText(ctx: Context, cyr: String): String {
        val reading = toBitik?.getTranscription(cyr.lowercase(tr)).orEmpty().ifEmpty { cyr }
        return TranscriptionProccessor().processTranscription_alphabet(reading, ctx)
    }
}
