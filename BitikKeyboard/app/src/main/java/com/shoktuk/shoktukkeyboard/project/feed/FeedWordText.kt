@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.suggestions.ScriptConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A word's Latin reading, and the other reading of each of its letters (same length). */
data class FeedReading(val main: String, val alt: String)

object FeedScript {
    /** Bitik paragraphs (and Arabic ones) read right to left, Latin ones left to right: the first letter decides. */
    fun isRightToLeft(line: String): Boolean {
        val first = line.codePoints().filter { Character.isLetter(it) || it in 0x10C00..0x10FFF }.findFirst()
        if (!first.isPresent) return false
        val c = first.asInt
        return c in 0x600..0x77F || c in 0x10C00..0x10FFF
    }

    /** How this phone reads Bitik right now (keyboard type, ң, the ай letter), sent with a post so readers can read it the way it was written. */
    fun currentProfile(context: android.content.Context): String = with(com.shoktuk.shoktukkeyboard.project.data.SettingsManager) {
        val variant = context.keyboardVariant
        val code = when (variant) { com.shoktuk.shoktukkeyboard.project.data.BitikVariant.CLASSIC -> "orig"; com.shoktuk.shoktukkeyboard.project.data.BitikVariant.SAMAGAN -> "mod"; else -> "std" }
        val ang = !(context.bitikDialect == com.shoktuk.shoktukkeyboard.project.data.BitikDialect.Orkon && context.angVariant == com.shoktuk.shoktukkeyboard.project.data.ANG_Letter_Variant.Off)
        val ay = variant != com.shoktuk.shoktukkeyboard.project.data.BitikVariant.CLASSIC && context.ajVariant == com.shoktuk.shoktukkeyboard.project.data.AJ_Letter_Variant.Jaa
        "var=$code;ang=${if (ang) 1 else 0};ay=${if (ay) 1 else 0}"
    }

    // The feed is written in Bitik, Latin or Arabic letters only. Everything that is not a letter is fine; a letter of any other script is not.
    // The rule lives online: the Worker (src/script.ts) checks posts with it and serves it at /script-rules. refreshRules() downloads it
    // when the Feed opens and keeps the last copy on the phone; this list is only the starting point until the first download.
    private val bundledLetters = listOf(
        // Latin: the whole script (every Latin block)
        0x41..0x5A, 0x61..0x7A, 0xAA..0xAA, 0xBA..0xBA, 0xC0..0x2AF, 0x2B0..0x2FF, 0x1D00..0x1DBF, 0x1E00..0x1EFF, 0x2071..0x2071, 0x207F..0x207F, 0x2090..0x209C, 0x212A..0x212B, 0x2132..0x2132, 0x214E..0x214E, 0x2C60..0x2C7F, 0xA720..0xA7FF, 0xAB30..0xAB6F, 0xFB00..0xFB06, 0xFF21..0xFF3A, 0xFF41..0xFF5A,
        // Cyrillic is not allowed, except the letters Russian does not have that Turkic alphabets use (Kyrgyz, Kazakh, Uzbek, Tatar, Bashkir, Azerbaijani, Turkmen, Karakalpak, Uyghur, Gagauz, Chuvash, Sakha/Yakut, Khakas, Altai, Tuvan, Kumyk ...): І Ј Ў Ғ Ҕ Җ Ҙ Қ Ҝ Ҡ Ң Ҥ Ҫ Ү Ұ Ҳ Ҹ Һ Ӏ Ӂ Ӌ Ӑ Ӓ Ӗ Ә Ӧ Ө Ӱ Ӳ and their small forms
        0x406..0x406, 0x456..0x456, 0x408..0x408, 0x458..0x458, 0x40E..0x40E, 0x45E..0x45E, 0x492..0x49D, 0x4A0..0x4A5, 0x4AA..0x4AB, 0x4AE..0x4B3, 0x4B8..0x4BB, 0x4C0..0x4C2, 0x4CB..0x4CC, 0x4CF..0x4CF, 0x4D0..0x4D3, 0x4D6..0x4D9, 0x4E6..0x4E9, 0x4F0..0x4F3,
        // Arabic: the whole script (Arabic, Persian, Urdu, Pashto, Sindhi, Uyghur, Kazakh, Ottoman ... letters)
        0x600..0x6FF, 0x750..0x77F, 0x870..0x89F, 0x8A0..0x8FF, 0xFB50..0xFDFF, 0xFE70..0xFEFF, 0x10EC0..0x10EFF, 0x1EE00..0x1EEFF,
        // Bitik: Old Turkic, Old Uyghur
        0x10C00..0x10C4F, 0x10F70..0x10FAF,
    )

    @Volatile private var allowedLetters: List<IntRange> = bundledLetters
    private var rulesLoaded = false

    /** Uses the rule saved from the last visit, then downloads the current one (a small file). Quietly does nothing when offline. */
    suspend fun refreshRules(context: android.content.Context) {
        val prefs = context.applicationContext.getSharedPreferences("FeedScriptRules", android.content.Context.MODE_PRIVATE)
        if (!rulesLoaded) { rulesLoaded = true; parseRules(prefs.getString("allowed", null))?.let { allowedLetters = it } }
        val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val connection = java.net.URL(FeedConfig.apiBaseUrl + "/script-rules").openConnection()
                connection.connectTimeout = 10_000; connection.readTimeout = 10_000
                connection.getInputStream().bufferedReader().use { it.readText() }
            }.getOrNull()
        } ?: return
        val ranges = parseRules(text) ?: return
        allowedLetters = ranges
        prefs.edit().putString("allowed", text).apply()
    }

    /** A downloaded list is used only if it looks right (it must still accept "a" and a Bitik letter), so a broken answer can't lock everyone out. */
    private fun parseRules(text: String?): List<IntRange>? = runCatching {
        val array = org.json.JSONObject(text ?: return null).getJSONArray("allowed")
        val ranges = (0 until array.length()).map { val pair = array.getJSONArray(it); pair.getInt(0)..pair.getInt(1) }
        if (ranges.isEmpty() || ranges.size > 200 || ranges.any { it.isEmpty() } || ranges.none { 0x61 in it } || ranges.none { 0x10C00 in it }) null else ranges
    }.getOrNull()

    fun isAllowed(cp: Int): Boolean = when (Character.getType(cp).toByte()) {
        Character.UPPERCASE_LETTER, Character.LOWERCASE_LETTER, Character.TITLECASE_LETTER, Character.MODIFIER_LETTER, Character.OTHER_LETTER -> allowedLetters.any { cp in it }
        Character.CONTROL -> cp == '\n'.code
        Character.UNASSIGNED, Character.PRIVATE_USE, Character.SURROGATE -> false
        else -> true
    }

    /** The characters of [text] that break the rule, each listed once. */
    fun disallowed(text: String): List<String> = text.codePoints().toArray().filter { !isAllowed(it) }.distinct().map { String(Character.toChars(it)) }

    /** Bitik words are divided by ":" or "⁚" (and "·"), also when written without spaces: "a:b:c" is three words and two marks. A mark is a piece of its own (plain text, not part of any word's reading). Links and @mentions stay whole. */
    fun pieces(token: String): List<String> {
        if (!isBitik(token) || token.startsWith("http") || token.startsWith("@")) return listOf(token)
        val result = mutableListOf<String>()
        val current = StringBuilder()
        for (ch in token) {
            if (ch == ':' || ch == '\u205A' || ch == '\u00B7') {
                if (current.isNotEmpty()) { result.add(current.toString()); current.setLength(0) }
                result.add(ch.toString())
            } else current.append(ch)
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    fun isBitik(word: String) = word.codePoints().anyMatch { it in 0x10C00..0x10C4F || it in 0x10F70..0x10FAF }

    /** The Latin reading of a Bitik word with this phone's Bitik settings; empty for anything that is not Bitik. Call off the main thread. */
    fun reading(context: android.content.Context, word: String, profile: String? = null): FeedReading {
        if (!isBitik(word)) return FeedReading("", "")
        val result = ScriptConverter.convert(context, word, profile)
        val main = result.latin; val alt = result.latinAlt
        // Only letters are shown: punctuation stuck to the word is left out of the reading.
        val keep = main.indices.filter { main[it].isLetterOrDigit() }
        return FeedReading(
            keep.map { main[it] }.joinToString(""),
            keep.map { if (alt.length == main.length) alt[it] else main[it] }.joinToString(""),
        )
    }
}

/** Paints every letter the Feed doesn't allow (Cyrillic, ...) in [color] as it is typed, like on iOS. The text and its offsets stay as they are. */
class FeedDisallowedTransformation(private val color: androidx.compose.ui.graphics.Color) : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val builder = androidx.compose.ui.text.AnnotatedString.Builder(text)
        var i = 0
        while (i < text.length) {
            val cp = text.text.codePointAt(i)
            val n = Character.charCount(cp)
            if (!FeedScript.isAllowed(cp)) builder.addStyle(androidx.compose.ui.text.SpanStyle(color = color), i, i + n)
            i += n
        }
        return androidx.compose.ui.text.input.TransformedText(builder.toAnnotatedString(), androidx.compose.ui.text.input.OffsetMapping.Identity)
    }
}

private val mentionRegex = Regex("""^@([A-Za-z0-9_][A-Za-z0-9_.]{1,22}[A-Za-z0-9_])""")

/**
 * Post text where tapping a Bitik word shows its Latin reading beside it, in a soft pill; tapping again hides it.
 * Links open in the browser and @mentions open that person.
 */
@Composable
fun FeedWordText(text: String, size: TextUnit = 17.sp, profile: String? = null, onMention: (String) -> Unit = {}) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val shown = remember(text) { mutableStateMapOf<String, FeedReading>() }
    val accent = MaterialTheme.colorScheme.primary
    val lines = remember(text) { text.split("\n") }
    // The gap between words is the font's own space, and every space that was typed is kept: the post reads exactly as it was written.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val spaceGap = with(density) {
        val w = measurer.measure(" ", TextStyle(fontFamily = FeedFont.post, fontSize = size)).size.width.toDp()
        if (w.value > 0.5f) w else (size.value * 0.28f).dp
    }

    Column(Modifier.fillMaxWidth()) {
        lines.forEachIndexed { lineIndex, line ->
            val rtl = FeedScript.isRightToLeft(line)
            val direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                if (line.isBlank()) Box(Modifier.height((size.value * 1.2f).dp))
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.Bottom,
                ) {
                    line.split(" ").flatMap { token -> if (token.isEmpty()) listOf("" to false) else FeedScript.pieces(token).let { parts -> parts.mapIndexed { i, part -> part to (i < parts.lastIndex) } } }.forEachIndexed { wordIndex, (word, gluedNext) ->
                        // Each extra space of a double space: just a gap.
                        if (word.isEmpty()) { androidx.compose.foundation.layout.Spacer(Modifier.width(spaceGap)); return@forEachIndexed }
                        val id = "$lineIndex:$wordIndex"
                        val reading = shown[id]
                        val mention = mentionRegex.find(word)?.groupValues?.get(1)
                        val isLink = word.startsWith("http://") || word.startsWith("https://")
                        // Only a Bitik word (transcribed), a link or an @mention reacts to a tap; any other word passes the tap on, so it opens the post like the rest of the row.
                        val tappable = mention != null || isLink || reading != null || word.codePoints().anyMatch { it in 0x10C00..0x10C4F || it in 0x10F70..0x10FAF }
                        val wordStyle = TextStyle(fontFamily = FeedFont.post, fontSize = size, color = if (mention != null || isLink) Color(0xFF3D8BFD) else MaterialTheme.colorScheme.onSurface)
                        Row(
                            Modifier
                                // The gap sits after a word, on its trailing side (the left of a right-to-left word); pieces of one written-together token have none between them.
                                .padding(end = if (gluedNext) 0.dp else spaceGap)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (reading != null) accent.copy(alpha = 0.22f) else Color.Transparent)
                                .then(if (!tappable) Modifier else Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                    when {
                                        mention != null -> onMention(mention)
                                        isLink -> runCatching { uriHandler.openUri(word) }
                                        shown.containsKey(id) -> shown.remove(id)
                                        else -> scope.launch {
                                            val r = withContext(Dispatchers.Default) { FeedScript.reading(context, word, profile) }
                                            if (r.main.isNotEmpty()) shown[id] = r
                                        }
                                    }
                                })
                                .padding(horizontal = if (reading != null) 5.dp else 0.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            if (reading == null) Text(word, style = wordStyle)
                            else {
                                // Beside the word, on the side where it ends: left of a right-to-left word, right of a left-to-right one.
                                Text(word, style = wordStyle)
                                Box(Modifier.padding(horizontal = 5.dp).width(1.dp).height((size.value * 0.9f).dp).background(accent.copy(alpha = 0.6f)))
                                FeedReadingView(reading, size, tint = accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A reading, in the Feed's reading style: one line `[j/y]az`, or a letter with two readings as two half-size letters (other reading above). */
@Composable
fun FeedReadingView(reading: FeedReading, size: TextUnit, tint: Color, style: String = FeedSettings.readingStyle) {
    val main = reading.main.toList()
    val alt = reading.alt.toList()
    val pairs = main.indices.map { main[it] to (if (alt.size == main.size) alt[it] else main[it]) }
    val font = TextStyle(fontFamily = FeedFont.post, fontSize = size, color = tint)
    if (pairs.none { it.first != it.second }) {
        Text(reading.main, style = font, maxLines = 1)
    } else if (style == FeedSettings.BRACKETS) {
        Text(pairs.joinToString("") { if (it.first == it.second) "${it.first}" else "[${it.first}/${it.second}]" }, style = font, maxLines = 1)
    } else {
        val small = font.copy(fontSize = size * 0.6f, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false))
        Row(verticalAlignment = Alignment.Bottom) {
            pairs.forEach { (m, a) ->
                if (m == a) Text("$m", style = font)
                else Column(verticalArrangement = Arrangement.spacedBy((-size.value * 0.34f).dp)) {
                    Text("$a", style = small); Text("$m", style = small)
                }
            }
        }
    }
}
