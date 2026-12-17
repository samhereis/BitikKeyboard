package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.material3.LocalTextStyle

/*
 * Every Old Turkic (Bitik) letter in the Feed is drawn in Zamanchak, whatever font the rest of the text uses (like iOS, where
 * Zamanchak is the fallback behind the system font). The Feed's files use this `Text` (same package, so no import is needed):
 * text without a Bitik letter goes straight to Material's Text; otherwise the Bitik runs get the Zamanchak family.
 */

private fun isOldTurkic(cp: Int) = cp in 0x10C00..0x10C4F

/** The text with every run of Old Turkic letters set in Zamanchak (null when there is none, so nothing changes). */
internal fun withZamanchak(text: AnnotatedString): AnnotatedString? {
    val s = text.text
    if (s.none { it.isHighSurrogate() }) return null
    var any = false
    val built = buildAnnotatedString {
        append(text)
        var i = 0
        while (i < s.length) {
            val cp = s.codePointAt(i)
            if (isOldTurkic(cp)) {
                val start = i
                while (i < s.length && isOldTurkic(s.codePointAt(i))) i += Character.charCount(s.codePointAt(i))
                addStyle(SpanStyle(fontFamily = FeedFont.zamanchak), start, i)
                any = true
            } else i += Character.charCount(cp)
        }
    }
    return if (any) built else null
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    val marked = withZamanchak(AnnotatedString(text))
    if (marked != null) {
        androidx.compose.material3.Text(
            text = marked, modifier = modifier, color = color, fontSize = fontSize, fontStyle = fontStyle, fontWeight = fontWeight, fontFamily = fontFamily,
            letterSpacing = letterSpacing, textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight, overflow = overflow,
            softWrap = softWrap, maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout ?: {}, style = style,
        )
    } else {
        androidx.compose.material3.Text(
            text = text, modifier = modifier, color = color, fontSize = fontSize, fontStyle = fontStyle, fontWeight = fontWeight, fontFamily = fontFamily,
            letterSpacing = letterSpacing, textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight, overflow = overflow,
            softWrap = softWrap, maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout, style = style,
        )
    }
}
