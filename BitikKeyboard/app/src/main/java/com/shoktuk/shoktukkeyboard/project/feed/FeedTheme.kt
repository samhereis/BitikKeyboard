package com.shoktuk.shoktukkeyboard.project.feed

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.R

/**
 * Balsamiq Sans for Latin and Cyrillic with Zamanchak behind it for the Bitik letters (Zamanchak has Latin letters of its
 * own, so it cannot go first). Posts always use it; so does the interface when the Feed is in Bitik. Before Android 10,
 * which cannot chain fonts, it is Zamanchak alone.
 */
object FeedFont {
    /** Zamanchak 2: the Feed's Bitik font (the keyboard keeps the original Zamanchak). */
    var zamanchak: FontFamily = FontFamily(Font(R.font.zamanchak_2))
        private set
    val post: FontFamily get() = zamanchak

    /** Puts Balsamiq Sans in front of Zamanchak. Called once, before the first screen. */
    fun load(resources: android.content.res.Resources) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return
        fun file(id: Int) = android.graphics.fonts.Font.Builder(resources, id).build()
        fun family(first: Int, vararg more: Int) =
            android.graphics.fonts.FontFamily.Builder(file(first)).apply { more.forEach { addFont(file(it)) } }.build()
        val typeface = android.graphics.Typeface.CustomFallbackBuilder(family(R.font.balsamiq_sans_regular, R.font.balsamiq_sans_bold))
            .addCustomFallback(family(R.font.zamanchak_2))
            .setSystemFallback("sans-serif")
            .build()
        zamanchak = FontFamily(typeface)
    }

    /** The family for interface text: Zamanchak as the main font in Bitik, Balsamiq Sans otherwise. */
    val ui: FontFamily get() = if (FeedSettings.isBitikInterface) zamanchak else com.shoktuk.shoktukkeyboard.ui.theme.AppFont
}

object FeedTheme {
    /** The colours a person can pick for their symbols (the server stores the index, 0-11). The first six are the defaults from the id: only add at the end. */
    val palette = listOf(
        Color(0xFFBD4F33), Color(0xFFC78F29), Color(0xFF3D5794), Color(0xFF5C8045), Color(0xFF85456F), Color(0xFF526B7A),
        Color(0xFFC74D6B), Color(0xFF268085), Color(0xFF6B52A8), Color(0xFF4D4F57), Color(0xFF4085C7), Color(0xFFA62933),
    )
    private const val defaultColors = 6

    /** Not Object.hashCode: it must give the same number on every launch and on the iPhone, so a person's picture is the same everywhere. */
    fun stableHash(text: String): Long {
        var h = 7L
        text.codePoints().forEach { h = (h * 31 + it) and 0xFFFFFFFFL }
        return h
    }

    fun sealColor(seed: String, index: Int?): Color = palette[((index ?: (stableHash(seed) % defaultColors).toInt())) % palette.size]

    /** One of the 73 Old Turkic letters (U+10C00..U+10C48), chosen from the seed: each person's mark. */
    fun sealGlyph(seed: String): String = String(Character.toChars(0x10C00 + (stableHash("$seed·") % 73).toInt()))
}

/** A round avatar: the person's photo, their one or two symbols, or a Bitik letter that stays the same for the same person. */
@Composable
fun FeedAvatar(seed: String, size: Dp = 36.dp, text: String? = null, imageVersion: Long? = null, color: Int? = null) {
    val photo = if (imageVersion != null) remember(seed, imageVersion) { FeedApi.avatarUrl(seed, imageVersion) } else null
    val pixels = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx() }
    val bitmap = photo?.let { rememberRemoteBitmap(it, pixels, pixels) }
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(FeedTheme.sealColor(seed, color)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else if (photo == null) {
            val symbols = text?.takeIf { it.isNotEmpty() }
            val label = symbols ?: FeedTheme.sealGlyph(seed)
            val factor = if (symbols != null && symbols.codePointCount(0, symbols.length) >= 2) 0.38f else 0.5f
            Text(label, color = Color.White, fontFamily = FeedFont.post, fontSize = (size.value * factor).sp, maxLines = 1, overflow = TextOverflow.Clip)
        }
    }
}

/** "now", "5 min", "3 h", "2 d" in the Feed's language. */
fun feedTimeAgo(context: android.content.Context, createdAt: Long): String {
    val seconds = ((System.currentTimeMillis() - createdAt) / 1000).coerceAtLeast(0)
    return when {
        seconds < 60 -> FeedText.t(context, "agoNow")
        seconds < 3600 -> FeedText.t(context, "agoMinutes", (seconds / 60).toInt())
        seconds < 86400 -> FeedText.t(context, "agoHours", (seconds / 3600).toInt())
        else -> FeedText.t(context, "agoDays", (seconds / 86400).toInt())
    }
}

/** Text in the Feed's own font (Zamanchak when the Feed is in Bitik). */
@Composable
fun feedStyle(base: TextStyle = MaterialTheme.typography.bodyMedium, size: TextUnit = TextUnit.Unspecified): TextStyle =
    base.copy(fontFamily = FeedFont.ui, fontSize = if (size == TextUnit.Unspecified) base.fontSize else size)
