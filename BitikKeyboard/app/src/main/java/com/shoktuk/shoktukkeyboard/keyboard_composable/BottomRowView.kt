package com.shoktuk.shoktukkeyboard.keyboard

import Haptics
import kotlinx.coroutines.withTimeoutOrNull
import com.shoktuk.shoktukkeyboard.keyboard.SpaceCarouselPicker
import androidx.compose.ui.graphics.toArgb
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.keyboard.core.LayoutChoice
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.wordSeparator
import com.shoktuk.shoktukkeyboard.project.data.WordSeparator
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

@Composable
fun BottomRowView(
    isSymbolsEnabled: MutableState<Boolean>,
    isShiftEnabled: MutableState<Boolean>,
    onKeyPress: (String) -> Unit = {},
    lastButton_WhileHolding: (String) -> Unit = {},
    onSwitcherClick: () -> Unit = {},
    onSwitcherHold: () -> Unit = {},
    onAlphabetChange: () -> Unit = {},
    switcherTitle: String = "🅰😀",
    switcherTitle_Alt: String = "⓬😀",
    lastButton: String = "arrow.turn.down.left",
    onAdjustCursor: (Int) -> Unit = {}
) {
    // The old keyboard's bottom row does not depend on how many letters a row has (an 11-key Arabic page keeps the same bottom row):
    // its keys are fixed shares of a tenth of the screen, space takes the rest. Each key here also carries ~1% of the screen in gaps.
    val screenDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.toFloat()
    val unit = screenDp / 10f
    val gap = screenDp * 0.0095f
    // Bitik's bottom row has the word separator key too: the old keyboard makes its outer keys 23px (~7.7dp) narrower there.
    val bitikTrim = if (KeyboardViewControllerBase.writingSystemState.value == WritingSystem.Bitik) 7.67f else 0f
    // Those widths are phone sizes. A tablet's labels are larger, so there the keys are shares of the screen instead.
    val isTablet = isTabletLayout()
    val switchWidth = if (isTablet) (unit * 1.4f).dp else (58.83f - bitikTrim * 0.87f).dp   // measured against the old keyboard (visible pill 151 px, Bitik 131 px at 3x)
    val punctWidth = if (isTablet) unit.dp else 35.dp   // 0.78 of a normal system key, like the old keyboard (105 px at 3x); the side pills take the freed room
    val extraGap = 2.dp      // the old gaps between the keys are ~2dp wider than the Compose key padding alone gives
    val enterWidth = if (isTablet) (unit * 1.4f).dp else (58.83f - bitikTrim * 0.82f).dp
    val ctx = LocalContext.current
    // The old keyboard draws the switcher's and the comma's text a good quarter larger than a system key's usual text (measured: 1.29x).
    val rowLabelSize = with(androidx.compose.ui.platform.LocalDensity.current) {
        (com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.getSystemButtonStyle(ctx).textSizeSp * 1.29f).dp.toSp()
    }

    val keyboardMode = KeyboardViewControllerBase.keyboardModeState.value
    val writingSystem = KeyboardViewControllerBase.writingSystemState.value
    if (isTablet && keyboardMode == KeyboardState.Main && !isSymbolsEnabled.value) {
        TabletBottomRow(isShiftEnabled, onKeyPress, onSwitcherClick, onSwitcherHold, onAdjustCursor)
        return
    }
    // Like the old keyboard: Bitik (and Arabic) read right to left, so the comma sits on the other side and is the Bitik one.
    val isBitik = writingSystem == WritingSystem.Bitik
    val isBitikMain = keyboardMode == KeyboardState.Main && isBitik
    val keyFeedback = rememberKeyFeedback()

    val comma = commaFor(writingSystem)
    val commaAlt = if (comma == ",") "⹁" else ","
    val tint = KeyboardStyle.getColor(2)

    // The old row has ~18 px of margin on both sides at 3x.
    Row(Modifier.padding(start = 1.dp, end = 1.33.dp)) {
        KeyButton(
            // As the old row: the 12 label only on the letters page; every other page (symbols, saved strings) offers the way back to the letters.
            title = if (keyboardMode != KeyboardState.Main || isSymbolsEnabled.value) switcherTitle else switcherTitle_Alt,
            emojiSizeOverride = rowLabelSize,
            isSystem = true,
            width = switchWidth,
            backgroundColorIndex = 6,
            circular = true,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = { onSwitcherClick() },
            onLongPress = { onSwitcherHold() }
        )

        Spacer(Modifier.width(1.7.dp))
        // Comma on the left of the space, dot on the right (every alphabet); hold for the other comma.
        KeyButton(
            title = comma,
            textSizeOverride = rowLabelSize,
            isSystem = true,
            width = punctWidth,
            backgroundColorIndex = 1,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = { onKeyPress("sys$comma ") },
            onLongPress = { onKeyPress("sys$commaAlt ") }
        )

        Spacer(Modifier.width(extraGap))
        // The keyboard switcher again, just before the space bar, where Gboard has its globe.
        KeyButton(
            icon = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AssetIcon(assetPath = com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.LANGUAGE_ICON_FILE, tint = tint, modifier = Modifier.size(20.dp))
                }
            },
            isSystem = true,
            width = punctWidth,
            backgroundColorIndex = 6,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = {
                (ctx.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager)
                    .showInputMethodPicker()
            }
        )

        Spacer(Modifier.width(extraGap))
        val canSwitchKeyboard = LayoutChoice.availableWritingSystems(ctx).size > 1
        SpaceButton(
            modifier = Modifier.weight(1f),
            label = KeyboardViewControllerBase.context.switcherLabel(writingSystem),
            showArrows = canSwitchKeyboard,
            onSpace = { keyFeedback(); onKeyPress("sys ") },
            canSwitchKeyboard = canSwitchKeyboard,
            onCursorMove = { delta ->
                try {
                    KeyboardViewControllerBase.context.moveCursor(delta)
                } catch (_: Exception) {}
            }
        )

        if (isBitik && KeyboardViewControllerBase.context.wordSeparator != WordSeparator.Off) {
            Spacer(Modifier.width(2.dp))
            val ws = when (KeyboardViewControllerBase.context.wordSeparator) {
                WordSeparator.NoSpace -> "⁚"
                WordSeparator.SpaceBefore -> "⁚ "
                WordSeparator.ArroundSpace -> " ⁚ "
                WordSeparator.Off -> "⁚"
            }
            KeyButton(
                modifier = Modifier.weight(1f),
                title = "⁚",
                isSystem = true,
                backgroundColorIndex = 1,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = { onKeyPress("sys$ws") },
                // As in the old keyboard: a hold types a colon, a sideways drag moves the cursor.
                onLongPress = { onKeyPress("sys:") },
                onCursorDrag = { delta -> onAdjustCursor(delta) }
            )
        }

        // The old dot key is 6 px wider on Arabic and Cyrillic (3 px into each neighbouring gap).
        val wideDot = writingSystem == WritingSystem.Arab || writingSystem == WritingSystem.Kiril
        Spacer(Modifier.width(if (wideDot) extraGap - 1.dp else extraGap))
        // The dot: hold it for the comma. Its hints show what it holds.
        val dotKey = dotKeyFor(writingSystem)
        val dotChar = dotKey.lowercase
        KeyButton(
            key = dotKey,
            isSystem = true,
            width = if (wideDot) punctWidth + 2.dp else punctWidth,
            backgroundColorIndex = 1,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = { onKeyPress("sys$dotChar ") },
            onAlternate = { onKeyPress(if (it == "'") "sys$it" else "sys$it ") }
        )

        Spacer(Modifier.width(if (wideDot) 0.7.dp else 1.7.dp))
        val enterIcon = com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.enterIconFor(KeyboardViewControllerBase.imeActionState.value)

        KeyButton(
            title = "",
            icon = {
                AssetIcon(
                    assetPath = if (keyboardMode == KeyboardState.SavedStrings) "icons/delete_icon.png" else enterIcon,
                    tint = KeyboardStyle.getColor(2)
                )
            },
            isSystem = true,
            width = enterWidth,
            backgroundColorIndex = 6,
            circular = true,
            isShiftEnabled = isShiftEnabled,
            whilePressing = { lastButton_WhileHolding("\n") },
            onCursorDrag = if (keyboardMode == KeyboardState.SavedStrings) null else { delta -> onAdjustCursor(delta) },
            onKeyPress = {
                if (keyboardMode == KeyboardState.SavedStrings) {
                    onKeyPress("delete")
                } else {
                    onKeyPress("\n")
                }
            }
        )
    }
}

/** Bitik and Arabic read right to left, so their comma is the turned one. */
internal fun commaFor(writingSystem: WritingSystem): String =
    if (writingSystem == WritingSystem.Bitik || writingSystem == WritingSystem.Arab) "⹁" else ","

/** The dot key: its hints show what it holds, and holding it opens a popup of the other text symbols, as in the old keyboard. */
internal fun dotKeyFor(writingSystem: WritingSystem): KeyboardKey {
    val comma = commaFor(writingSystem)
    val dot = if (writingSystem == WritingSystem.Bitik) "·" else "."
    val otherDot = if (writingSystem == WritingSystem.Bitik) "." else "·"
    val alternates = listOf(comma, otherDot, "!", "?", ";", "'")
    return KeyboardKey(
        name = "dot", lowercase = dot, lowerCaseRomanization = comma, lowerCaseRomanization2 = "?!", lowerCaseHold = otherDot,
        uppercase = dot, upperCaseRomanization = comma, upperCaseRomanization2 = "?!", upperCaseHold = otherDot,
        lowerCaseAlternates = alternates, upperCaseAlternates = alternates
    )
}

@Composable
internal fun SpaceButton(
    modifier: Modifier = Modifier,
    label: String,
    showArrows: Boolean,
    onSpace: () -> Unit,
    canSwitchKeyboard: Boolean,
    onCursorMove: (Int) -> Unit
) {
    val density = LocalDensity.current
    val view = androidx.compose.ui.platform.LocalView.current
    val controller = KeyboardViewControllerBase.context
    var shownLabel by remember(label) { mutableStateOf(label) }
    var anchor by remember { mutableStateOf<View?>(null) }
    val textColorInt = KeyboardStyle.getColor(2).toArgb()
    val fillInt = KeyboardStyle.getColor(1).toArgb()
    val picker = remember(label) {
        SpaceCarouselPicker(
            service = controller, textColor = textColorInt, fill = fillInt,
            systems = { LayoutChoice.availableWritingSystems(controller) },
            current = { KeyboardViewControllerBase.current_writingSystem },
            onLabel = { shownLabel = it },
            switchTo = { controller.switchAlphabetTo(it) },
            reload = { controller.reloadKeyboard() }
        )
    }
    val keyHeight = KeyboardStyle.rowHeight()
    val bg = KeyboardStyle.getColor(1)
    var isPressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(keyHeight)
            .padding(
                start = KeyboardStyle.keySidePadding,
                end = KeyboardStyle.keySidePadding,
                top = KeyboardStyle.keyTopPadding,
                bottom = KeyboardStyle.keyTopPadding
            )
            .pointerInput(Unit) {
                val stepPx = with(density) { 12.dp.toPx() }
                val holdMillis = 400L
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    var lastStep = 0
                    var accumulated = 0f
                    var didDrag = false
                    var picking = false
                    val slop = with(density) { 12.dp.toPx() }
                    val loc = IntArray(2)

                    fun raw(x: Float, y: Float): Pair<Float, Float> {
                        anchor?.getLocationOnScreen(loc)
                        return (loc[0] + x) to (loc[1] + y)
                    }

                    try {
                        // Holding first (where there is a picker) lets the drag choose a keyboard; a plain drag moves the cursor.
                        val moved = withTimeoutOrNull(holdMillis) {
                            // Waits for the finger to leave the slop circle (a drag) or to lift (a tap); a hold times out.
                            var out = false
                            while (!out) {
                                val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!c.pressed) break
                                accumulated += (c.position - c.previousPosition).x
                                c.consume()
                                if (kotlin.math.abs(accumulated) > slop) out = true
                            }
                            out
                        }
                        if (moved == null && canSwitchKeyboard) {
                            // The hold registered with the finger still down.
                            picking = true
                            anchor?.let { a ->
                                Haptics.longPress(a)
                                val (rx, _) = raw(down.position.x, down.position.y)
                                picker.open(a, rx)
                            }
                            drag(down.id) { change ->
                                val (rx, ry) = raw(change.position.x, change.position.y)
                                anchor?.let { picker.move(it, rx, ry) }
                                change.consume()
                            }
                        } else if (moved == null || moved == true) {
                            didDrag = true
                            CursorDrag.active = true
                            accumulated = 0f
                            drag(down.id) { change ->
                                accumulated += (change.position - change.previousPosition).x
                                val step = (accumulated / stepPx).toInt()
                                if (step != lastStep) {
                                    val delta = step - lastStep
                                    lastStep = step
                                    onCursorMove(delta)
                                }
                                change.consume()
                            }
                        }
                    } catch (_: Exception) {}

                    isPressed = false
                    CursorDrag.active = false
                    if (picking) picker.close(up = true)
                    else if (!didDrag && accumulated.let { kotlin.math.abs(it) <= slop }) onSpace()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // An invisible view with the key's bounds: the carousel's anchor, so it floats right above the space bar like the old one.
        androidx.compose.ui.viewinterop.AndroidView(factory = { View(it).also { v -> anchor = v } }, modifier = Modifier.matchParentSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(KeyboardStyle.buttonCornerRadius))
                .background(bg)
        ) {
            val muted = KeyboardStyle.getColor(2).copy(alpha = 0.43f)
            val dragging = CursorDrag.active
            Box(Modifier.fillMaxSize().alpha(if (dragging) 0.16f else 0f).background(KeyboardStyle.getColor(2)))
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.shoktuk.shoktukkeyboard.R.drawable.ic_drag_all),
                contentDescription = null, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(KeyboardStyle.getColor(2)),
                modifier = Modifier.size(26.dp).align(Alignment.Center).alpha(if (dragging) 1f else 0f)
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp).alpha(if (CursorDrag.labelsHidden) 0f else 1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("◂", color = muted, fontSize = 24.sp, modifier = Modifier.alpha(if (showArrows) 1f else 0f))
                Text(
                    text = shownLabel, color = muted, maxLines = 1, textAlign = TextAlign.Center,
                    fontFamily = KeyboardStyle.bitikFontFamily(alwaysBitik = label.any { Character.isSurrogate(it) }),
                    fontSize = 14.sp, modifier = Modifier.weight(1f)
                )
                Text("▸", color = muted, fontSize = 24.sp, modifier = Modifier.alpha(if (showArrows) 1f else 0f))
            }
        }
    }
}
