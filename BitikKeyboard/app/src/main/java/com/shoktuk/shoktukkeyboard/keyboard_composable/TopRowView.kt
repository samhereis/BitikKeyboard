package com.shoktuk.shoktukkeyboard.keyboard

import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.suggestionsEnabled
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import com.shoktuk.shoktukkeyboard.keyboard.BitikSuggestionStrip
import android.content.Context
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.ui.graphics.drawscope.scale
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.ui.theme.ShoktukKeyboardTheme
import com.shoktuk.shoktukkeyboard.project.data.BitikVariant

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

/** Auto Bitik: a plain icon while off, the same rainbow ring the Bitik suggestion gets while on. */
@Composable
private fun AutoBitikButton(modifier: Modifier, active: Boolean, tint: Color, onClick: () -> Unit) {
    TopRowButton(modifier, onClick = onClick) {
        if (active) {
            // Wider than the icon, so a capsule; the same 44 x 30 as on iOS.
            AuroraGlow(44.dp / 48, Modifier.requiredSize(44.dp, 30.dp))
        }
        AutoBitikLoop(tint, Modifier.requiredSize(topRowIconSize))
    }
}

/**
 * "A" and the Bitik letter U+10C0C, each three strokes on an 18 x 18 grid (x, y pairs; the letter on Zamanchak's centre
 * lines), so one turns into the other point by point: the legs of "A" lift into the letter's roof, and the crossbar opens
 * into the two strokes under it. The iOS app draws the same points (AutoBitikGlyph).
 */
private val autoBitikA = arrayOf(floatArrayOf(3f, 16.15f, 9f, 1.9f, 15f, 16.15f), floatArrayOf(5.2f, 10.9f, 12.8f, 10.9f), floatArrayOf(12.8f, 10.9f, 5.2f, 10.9f))
private val autoBitikLetter = arrayOf(floatArrayOf(2.15f, 9f, 9f, 1.9f, 15.85f, 9f), floatArrayOf(4.35f, 6.8f, 13.3f, 16.15f), floatArrayOf(13.65f, 6.8f, 4.7f, 16.15f))

/**
 * Auto Bitik's icon: "A" turning into the Bitik letter and back every 5 s, in the colour of the other icons. Frames are
 * drawn only while it turns (and only the drawing reads how far it is), and none while the keyboard is not on screen.
 */
@Composable
private fun AutoBitikLoop(tint: Color, modifier: Modifier) {
    val turned = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        val turn = androidx.compose.animation.core.CubicBezierEasing(0.6f, 0f, 0.2f, 1f)
        // Each letter rests 1.75 s, each change takes 0.75 s.
        while (true) {
            kotlinx.coroutines.delay(1750)
            turned.animateTo(1f, tween(750, easing = turn))
            kotlinx.coroutines.delay(1750)
            turned.animateTo(0f, tween(750, easing = turn))
        }
    }
    val path = remember { androidx.compose.ui.graphics.Path() }
    Canvas(modifier) {
        // The two letters together span 2.15..15.85 by 1.9..16.15 of their grid; that is stretched to fill the icon.
        val line = topRowStroke.toPx()
        val at = turned.value
        path.reset()
        autoBitikA.forEachIndexed { stroke, a ->
            val b = autoBitikLetter[stroke]
            for (i in a.indices step 2) {
                val x = line / 2 + (a[i] + (b[i] - a[i]) * at - 2.15f) / 13.7f * (size.width - line)
                val y = line / 2 + (a[i + 1] + (b[i + 1] - a[i + 1]) * at - 1.9f) / 14.25f * (size.height - line)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
        }
        drawPath(path, tint, style = Stroke(line, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** The system colours the iOS glow turns through. */
private val auroraColors = intArrayOf(0xFFFF453A.toInt(), 0xFFFF9F0A.toInt(), 0xFFFFD60A.toInt(), 0xFF32D74B.toInt(), 0xFF64D2FF.toInt(), 0xFF0A84FF.toInt(), 0xFFBF5AF2.toInt(), 0xFFFF375F.toInt(), 0xFFFF453A.toInt())

/**
 * The iOS app's AuroraGlow: a capsule with a thin edge and a soft glow reaching inwards, the colours going round it
 * every 6 s. The softness is a few faint strokes of growing width on top of each other, which looks like a blur and
 * works on every Android version. [unit] sets how wide those strokes are.
 */
@Composable
private fun AuroraGlow(unit: Dp, modifier: Modifier) {
    val angle by rememberInfiniteTransition(label = "aurora")
        .animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "angle")
    val turn = remember { android.graphics.Matrix() }
    Spacer(modifier.drawWithCache {
        val shader = android.graphics.SweepGradient(size.width / 2, size.height / 2, auroraColors, null)
        val brush = androidx.compose.ui.graphics.ShaderBrush(shader)
        val capsule = androidx.compose.ui.graphics.Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, androidx.compose.ui.geometry.CornerRadius(size.height / 2)))
        }
        val step = unit.toPx()
        val edge = 1.2f * step
        onDrawBehind {
            // The shape stays; only the colours turn.
            turn.setRotate(angle, size.width / 2, size.height / 2)
            shader.setLocalMatrix(turn)
            clipPath(capsule) {
                for (i in 1..8) drawPath(capsule, brush, alpha = 0.075f, style = Stroke(i * 2.6f * step))
            }
            drawRoundRect(
                brush = brush,
                topLeft = androidx.compose.ui.geometry.Offset(edge / 2, edge / 2),
                size = androidx.compose.ui.geometry.Size(size.width - edge, size.height - edge),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius((size.height - edge) / 2),
                style = Stroke(edge)
            )
        }
    })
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
            TopRowButton(btn, onAlphabetChange) { TopRowKeyboardIcon(alphabetLabel, tint) }
            TopRowButton(btn, { onModeChange(KeyboardState.SavedStrings) }) { TopRowStarIcon(tint) }
            TopRowButton(btn, { onModeChange(KeyboardState.Emojis) }) { TopRowEmojiIcon() }
            // The Feed button, with the "Beta" badge; it opens the app on the Feed.
            TopRowButton(btn, { openFeed(ctx) }) {
                // The badge is anchored to the icon itself (not the button), overlapping its top right corner.
                Box(Modifier.requiredSize(topRowVectorSize)) {
                    Image(
                        painter = painterResource(com.shoktuk.shoktukkeyboard.R.drawable.ic_key_chat),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(tint),
                        // 26 units tall in a box of 24: the extra hangs below, for the tail.
                        modifier = Modifier.offset(y = topRowVectorSize / 24).requiredSize(topRowVectorSize, topRowVectorSize * (26f / 24))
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
                            .offset(x = 9.dp, y = (-2).dp)
                            .wrapContentSize(unbounded = true, align = Alignment.TopEnd)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFD92D20))
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            }
            AutoBitikButton(btn, KeyboardViewControllerBase.isAutoBitikActive, tint) { KeyboardViewControllerBase.context.toggleAutoBitik() }
            TopRowButton(btn, { onModeChange(KeyboardState.Resize) }) { TopRowResizeIcon(tint) }
            TopRowButton(btn.onGloballyPositioned { c -> c.boundsInWindow().center.let { GlideKeys.gear = android.graphics.PointF(it.x, it.y) } }, { onModeChange(KeyboardState.Settings) }) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Settings, contentDescription = null, tint = tint, modifier = Modifier.requiredSize(topRowVectorSize)) }
        }
        content()
    }
}

@Composable
fun TopRowView(
    onAlphabetChange: () -> Unit = {},
    onModeChange: (KeyboardState) -> Unit = {},
    transcription: State<Pair<String, String>> = KeyboardViewControllerBase.transcriptionState
) {
    val ctx = LocalContext.current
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
                // Not drawn while the buttons are up: its cards are not clipped and could show among them.
                modifier = Modifier.then(if (stripEmpty) Modifier.width(1.dp).alpha(0f) else Modifier.fillMaxWidth()).height(heightDp),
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
