package com.shoktuk.shoktukkeyboard.keyboard

import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.suggestionsEnabled
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.keyboard.BitikSuggestionStrip
import android.content.Context
import androidx.compose.material.icons.filled.Forum
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.ui.theme.ShoktukKeyboardTheme
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.shoktuk.shoktukkeyboard.project.data.BitikVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun openFeed(context: Context) {
    val intent = android.content.Intent(context, com.shoktuk.shoktukkeyboard.MainActivity::class.java)
        .putExtra(com.shoktuk.shoktukkeyboard.MainActivity.EXTRA_DESTINATION, com.shoktuk.shoktukkeyboard.project.screens.navigation.MainTabs.FEED.route)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
    context.startActivity(intent)
}

/** A flat top-row button (no key background): the glyph sits centred, tinted like the system keys. */
@Composable
private fun TopRowButton(modifier: Modifier = Modifier, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val keyFeedback = rememberKeyFeedback()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .pointerInput(Unit) { detectTapGestures { keyFeedback(); onClick() } },
        content = content
    )
}

@Composable
private fun TopRowIcon(@androidx.annotation.DrawableRes res: Int, size: Dp, tint: Color) {
    Image(
        painter = painterResource(res),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tint),
        modifier = Modifier.size(size)
    )
}

@Composable
private fun TopRowGlyph(text: String, size: Dp, tint: Color, bitik: Boolean = false) {
    Text(
        text = text,
        color = tint,
        fontSize = with(LocalDensity.current) { size.toSp() },
        fontFamily = if (bitik) KeyboardStyle.bitikFontFamily(alwaysBitik = true) else null,
        maxLines = 1
    )
}

/** Auto Bitik: a plain icon while off, the same rainbow ring the Bitik suggestion gets while on. */
@Composable
private fun AutoBitikButton(modifier: Modifier, active: Boolean, size: Dp, tint: Color, onClick: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "autoBitikRing")
    val angle by if (active) infinite.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "angle")
    else remember { mutableFloatStateOf(0f) }
    val brush = remember {
        Brush.sweepGradient(
            listOf(Color.Red, Color(0xFFFF9800), Color.Yellow, Color(0xFF4CAF50), Color.Cyan, Color(0xFF2196F3), Color(0xFF9C27B0), Color(0xFFFF4081), Color.Red)
        )
    }
    TopRowButton(modifier, onClick = onClick) {
        if (active) {
            Canvas(
                Modifier
                    .size(size * 1.7f)
                    .graphicsLayer { rotationZ = angle }
            ) { drawCircle(brush = brush, style = Stroke(4.dp.toPx())) }
        }
        TopRowIcon(com.shoktuk.shoktukkeyboard.R.drawable.ic_key_auto_bitik, size, tint)
    }
}

/**
 * The top row both writing-system rows share (the old keyboard's order): switch, star, emoji, Auto Bitik, [centre], resize, settings.
 */
@Composable
fun TopRowFrame(
    alphabetLabel: String,
    onAlphabetChange: () -> Unit,
    onModeChange: (KeyboardState) -> Unit = {},
    /** False while the content (suggestion strip, transcription) takes the whole row. */
    showButtons: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val tint = KeyboardStyle.getColor(2)
    val glyph = KeyboardStyle.rowHeight() / 3.5f

    // The six buttons always share the row evenly (the old keyboard's look); content, when there is some, replaces them.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(KeyboardStyle.rowHeight() / 1.5f)
    ) {
        // "Space between", like the old row: fixed-size buttons, the first and last at the edges, the same gap between every pair.
        if (showButtons) Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            // The old row's button widths: square on Latin and Cyrillic (so the suggestions get the room), a system key's width elsewhere.
            val ws = KeyboardViewControllerBase.writingSystemState.value
            val squareRow = ws == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Latin || ws == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Kiril
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val density = androidx.compose.ui.platform.LocalDensity.current
            val btnWidth = if (squareRow) KeyboardStyle.rowHeight() / 1.5f
            else with(density) { com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.getSystemButtonWidth(ctx).toDp() }
            // Seven buttons now (the Feed is one): never wider than their share of the screen.
            val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
            val btn = Modifier.width(minOf(btnWidth, screenW / 7.5f))
            TopRowButton(btn, onAlphabetChange) { TopRowGlyph(alphabetLabel, glyph, tint, bitik = true) }
            TopRowButton(btn, { onModeChange(KeyboardState.SavedStrings) }) { TopRowIcon(com.shoktuk.shoktukkeyboard.R.drawable.ic_key_star, glyph, tint) }
            TopRowButton(btn, { onModeChange(KeyboardState.Emojis) }) { TopRowGlyph("😀", glyph, tint) }
            // The same Feed button as the app's bottom bar (icon and "Beta" badge); it opens the app on the Feed.
            TopRowButton(btn, { openFeed(ctx) }) {
                // The badge is anchored to the icon itself (not the button), overlapping its top right corner.
                Box(Modifier.size(glyph * 1.15f)) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Forum,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        com.shoktuk.shoktukkeyboard.project.feed.ft("beta"),
                        color = Color.White,
                        fontSize = 7.sp,
                        lineHeight = 8.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 9.dp, y = (-3).dp)
                            .wrapContentSize(unbounded = true, align = Alignment.TopEnd)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFD92D20))
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            }
            AutoBitikButton(btn, KeyboardViewControllerBase.isAutoBitikActive, glyph, tint) { KeyboardViewControllerBase.context.toggleAutoBitik() }
            TopRowButton(btn, { onModeChange(KeyboardState.Resize) }) { TopRowIcon(com.shoktuk.shoktukkeyboard.R.drawable.ic_key_resize, glyph, tint) }
            TopRowButton(btn.onGloballyPositioned { c -> c.boundsInWindow().center.let { GlideKeys.gear = android.graphics.PointF(it.x, it.y) } }, { onModeChange(KeyboardState.Settings) }) { TopRowIcon(com.shoktuk.shoktukkeyboard.R.drawable.ic_key_settings, glyph, tint) }
        }
        content()
    }
}

@Composable
fun TopRowView(
    onKeyPress: (String) -> Unit = {},
    onAlphabetChange: () -> Unit = {},
    onModeChange: (KeyboardState) -> Unit = {},
    transcription: State<Pair<String, String>> = KeyboardViewControllerBase.transcriptionState
) {
    val ctx = LocalContext.current
    var strings by remember {
        mutableStateOf(
            listOf("𐰀𐰺𐰃𐰉𐰬𐰕", "𐰽𐰞𐰢𐱄𐰽𐰕𐰉𐰃", "𐰶𐰺𐰍𐰕𐰽𐱄𐰣", "𐰌𐰄𐱅𐰚", "𐱀𐰹𐱄𐰸")
        )
    }
    LaunchedEffect(Unit) {
        strings = loadSavedStrings(ctx).ifEmpty {
            listOf("𐰀𐰺𐰃𐰉𐰬𐰕", "𐰽𐰞𐰢𐱄𐰽𐰕𐰉𐰃", "𐰶𐰺𐰍𐰕𐰽𐱄𐰣", "𐰌𐰄𐱅𐰚", "𐱀𐰹𐱄𐰸")
        }
    }

    val showTranscription =
        KeyboardViewControllerBase.current_bitikVariant != BitikVariant.SAMAGAN &&
                KeyboardViewControllerBase.showTextTranscription

    val textColor = KeyboardStyle.getColor(2)
    val keyFeedback = rememberKeyFeedback()

    // The suggestion strip is the old keyboard's own View, hosted here: the same cards, the same word search.
    val suggestions = ctx.suggestionsEnabled(WritingSystem.Bitik)
    var stripEmpty by remember { mutableStateOf(true) }
    if (suggestions) {
        val density = LocalDensity.current
        val heightDp = KeyboardStyle.rowHeight() / 1.5f
        val tick = KeyboardViewControllerBase.suggestionTick.value
        Box(Modifier.fillMaxWidth().height(heightDp)) {
            if (stripEmpty) TopRowFrame(
                alphabetLabel = KeyboardViewControllerBase.alphabetLabelState.value,
                onAlphabetChange = onAlphabetChange,
                onModeChange = onModeChange
            )
            androidx.compose.ui.viewinterop.AndroidView(
                modifier = Modifier.then(if (stripEmpty) Modifier.width(1.dp) else Modifier.fillMaxWidth()).height(heightDp),
                factory = { c ->
                    val service = KeyboardViewControllerBase.context
                    KeyboardViewControllerBase.stripHook = { empty -> stripEmpty = empty }
                    BitikSuggestionStrip.onEmptyChanged = KeyboardViewControllerBase.stripHook!!
                    BitikSuggestionStrip.createContainer(service, with(density) { heightDp.roundToPx() }).also { it.layoutParams = android.view.ViewGroup.LayoutParams(-1, with(density) { heightDp.roundToPx() }) }
                },
                update = { strip ->
                    tick.hashCode()
                    strip.post {
                        val service = KeyboardViewControllerBase.context
                        service.bitikTranscriber?.let { BitikSuggestionStrip.update(service.currentInputConnection, it, strip) }
                    }
                })
        }
        return
    }

    val (primary, alt) = transcription.value
    val showPill = showTranscription && primary.isNotEmpty()
    TopRowFrame(
        alphabetLabel = KeyboardViewControllerBase.alphabetLabelState.value,
        onAlphabetChange = onAlphabetChange,
        onModeChange = onModeChange,
        showButtons = !showPill
    ) {
        if (showPill) Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("~ ", style = MaterialTheme.typography.bodySmall, color = textColor, fontFamily = KeyboardStyle.bitikFontFamily())
            val pairs = primary.zip(alt.padEnd(primary.length, ' '))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                items(pairs) { (bot, top) -> TwoFloorText(top.toString(), bot.toString(), textColor) }
            }
            Text(" ~", style = MaterialTheme.typography.bodySmall, color = textColor, fontFamily = KeyboardStyle.bitikFontFamily())
        }
    }
}

@Composable
fun TwoFloorText(top: String, bottom: String, textColor: Color = Color.Unspecified) {
    val fontFamily = KeyboardStyle.bitikFontFamily()
    val full = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily)
    val half = full.copy(fontSize = full.fontSize * 0.5f, lineHeight = full.fontSize * 0.55f)
    if (top.isBlank() || top == bottom) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(bottom, style = full, color = textColor, maxLines = 1)
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
               verticalArrangement = Arrangement.Center) {
            Text(top,     style = half.copy(fontWeight = FontWeight.Normal), color = textColor, maxLines = 1)
            Text(bottom,  style = half,                                       color = textColor, maxLines = 1)
        }
    }
}

@Preview(name = "TopRowView – Light", showBackground = true)
@Composable
private fun TopRowViewPreview_Light() {
    ShoktukKeyboardTheme(darkTheme = false) { TopRowView() }
}

@Preview(name = "TopRowView – Dark", showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TopRowViewPreview_Dark() {
    ShoktukKeyboardTheme(darkTheme = true) { TopRowView() }
}

private suspend fun loadSavedStrings(ctx: Context): List<String> = withContext(Dispatchers.IO) {
    val prefs = ctx.getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE)
    val raw   = prefs.getString("savedStringsJSON", "") ?: ""
    if (raw.isBlank()) return@withContext emptyList()
    return@withContext try {
        Gson().fromJson<List<String>>(raw, object : TypeToken<List<String>>() {}.type) ?: emptyList()
    } catch (_: Throwable) { emptyList() }
}
