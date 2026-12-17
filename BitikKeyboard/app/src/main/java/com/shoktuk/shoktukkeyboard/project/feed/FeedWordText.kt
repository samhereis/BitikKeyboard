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
import androidx.compose.material3.Text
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
                    line.split(" ").filter { it.isNotEmpty() }.forEachIndexed { wordIndex, word ->
                        val id = "$lineIndex:$wordIndex"
                        val reading = shown[id]
                        val mention = mentionRegex.find(word)?.groupValues?.get(1)
                        val isLink = word.startsWith("http://") || word.startsWith("https://")
                        val wordStyle = TextStyle(fontFamily = FeedFont.post, fontSize = size, color = if (mention != null || isLink) Color(0xFF3D8BFD) else MaterialTheme.colorScheme.onSurface)
                        Row(
                            Modifier
                                .padding(end = if (rtl) 0.dp else 5.dp, start = if (rtl) 5.dp else 0.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (reading != null) accent.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                    when {
                                        mention != null -> onMention(mention)
                                        isLink -> runCatching { uriHandler.openUri(word) }
                                        shown.containsKey(id) -> shown.remove(id)
                                        else -> scope.launch {
                                            val r = withContext(Dispatchers.Default) { FeedScript.reading(context, word, profile) }
                                            if (r.main.isNotEmpty()) shown[id] = r
                                        }
                                    }
                                }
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
