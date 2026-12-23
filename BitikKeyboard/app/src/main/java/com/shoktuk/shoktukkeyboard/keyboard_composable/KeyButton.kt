package com.shoktuk.shoktukkeyboard.keyboard

import androidx.compose.ui.draw.drawBehind
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.shadow
import Haptics
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.vibrations
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.project.data.Coloring
import com.shoktuk.shoktukkeyboard.project.data.LetterTranscription
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.coloring
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.letterTranscription
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** A combining mark on its own is shown on a dotted circle (as on the old keyboard). */
private fun String.markDisplay(): String =
    if (isNotEmpty() && Character.getType(codePointAt(0)) == Character.NON_SPACING_MARK.toInt()) "\u25CC" + this else this

@Composable
fun AssetIcon(assetPath: String, tint: Color, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(assetPath) {
        runCatching {
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
    if (bitmap != null) {
        // Same size as on the old keyboard: a square of key height / 2.5, centred.
        val side = with(androidx.compose.ui.platform.LocalDensity.current) { (KeyboardViewControllerBase.keyHeightPx.value / 2.5f).toDp() }
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Image(
                bitmap = bitmap, contentDescription = null, colorFilter = ColorFilter.tint(tint), contentScale = ContentScale.Fit, modifier = Modifier.size(side)
            )
        }
    }
}

@Composable
fun KeyButton(
    modifier: Modifier = Modifier,
    key: KeyboardKey? = null,
    title: String? = null,
    icon: (@Composable () -> Unit)? = null,
    isSystem: Boolean,
    circular: Boolean = false,
    width: Dp? = null,
    backgroundColorIndex: Int? = 0,
    textColor: Color? = null,
    scale: Float = 1f,
    previewOnTap: Boolean = false,
    isShiftEnabled: MutableState<Boolean> = mutableStateOf(true),
    onKeyPress: () -> Unit = {},
    onLongPress: () -> Unit = {},
    whilePressing: () -> Unit = {},
    sidePaddingLeft: Dp = KeyboardStyle.keySidePadding,
    sidePaddingRight: Dp = KeyboardStyle.keySidePadding,
    additionalOffsetX: Dp = 0.dp,
    /** What a long press on a letter key can pick (the key's own alternates popup); the chosen one is typed through this. */
    onAlternate: (String) -> Unit = {},
    /** The delete key: acts the moment it is touched, repeats after a 400 ms hold every 100 ms (each with its tap), [onPressEnd] when the finger leaves. */
    repeatOnHold: Boolean = false,
    onPressEnd: () -> Unit = {},
    /** The enter key: a sideways drag (past 12 dp) moves the cursor, one step per 10 dp; a plain tap or hold still types. */
    onCursorDrag: ((Int) -> Unit)? = null,
    /** The old keyboard sizes some system labels (the switcher, the comma) from the row height; null = the usual size of the key. */
    textSizeOverride: androidx.compose.ui.unit.TextUnit? = null,
    /** The same, but for the emoji in the label only (the switcher: its circled number keeps the usual size). */
    emojiSizeOverride: androidx.compose.ui.unit.TextUnit? = null,
    /** A small digit in the corner, for what a hold on a tablet's top row can type. */
    cornerHint: String? = null
) {
    // The picture the resize screen stretches shows plain keys, without the colouring.
    val coloringOn = isSystem || (!CursorDrag.snapshot && KeyboardViewControllerBase.context.coloring == Coloring.On)
    val bgIndex = if (!coloringOn) 1 else (backgroundColorIndex ?: 1)
    val showPreview = remember { mutableStateOf(false) }
    val isHolding = remember { mutableStateOf(false) }
    val keyHeight = with(LocalDensity.current) { ((KeyboardStyle.rowHeight().value * scale).dp) }

    val colors = KeyboardStyle.colors()
    val baseBgRaw = colors[bgIndex.coerceIn(0, colors.lastIndex)]
    val effTextColor = textColor ?: (if (isShiftEnabled.value && !isSystem) colors[3.coerceIn(
        0, colors.lastIndex
    )] else colors[2.coerceIn(0, colors.lastIndex)])

    val tamga = remember(
        key, title, isShiftEnabled.value
    ) { key?.let { if (isShiftEnabled.value) it.uppercase else it.lowercase } ?: (title ?: "") }
    val hintPrimary = remember(
        key, isShiftEnabled.value
    ) { key?.let { if (isShiftEnabled.value) it.upperCaseRomanization else it.lowerCaseRomanization } }
    val hintSecondary = remember(
        key, isShiftEnabled.value
    ) { key?.let { if (isShiftEnabled.value) it.upperCaseRomanization2 else it.lowerCaseRomanization2 } }
    val tamgaHold = remember(
        key, isShiftEnabled.value
    ) { key?.let { if (isShiftEnabled.value) it.upperCaseHold else it.lowerCaseHold } }
    val hintHold = remember(
        key, isShiftEnabled.value
    ) { key?.let { if (isShiftEnabled.value) it.upperCaseHoldHint else it.lowerCaseHoldHint } ?: "" }
    // The hold popup of the old keyboard: every alternate of the key except its own letter, with their hints.
    val altList: List<String> = remember(key, isShiftEnabled.value, tamga) {
        if (key == null) emptyList()
        else (if (isShiftEnabled.value) key.upperCaseAlternates else key.lowerCaseAlternates).filter { it != tamga }
    }
    val altHints: List<String> = remember(key, isShiftEnabled.value, tamga) {
        if (key == null) emptyList()
        else {
            val all = if (isShiftEnabled.value) key.upperCaseAlternates else key.lowerCaseAlternates
            val hints = if (isShiftEnabled.value) key.upperCaseAlternateHints else key.lowerCaseAlternateHints
            if (hints.isEmpty()) emptyList() else all.indices.filter { all[it] != tamga }.map { hints.getOrElse(it) { "" } }
        }
    }
    val opensOnTouch = key?.name == "modifiers"
    val usePicker = altList.isNotEmpty()
    // The picker's gesture handler must outlive a change of these: shift on / off gives every key a new list of alternates, and a handler that
    // restarted with it dropped the tap that was under way (the first letter after a full stop went missing when typing fast).
    val altListNow by rememberUpdatedState(altList)
    val altHintsNow by rememberUpdatedState(altHints)
    val onKeyPressNow by rememberUpdatedState(onKeyPress)
    val onAlternateNow by rememberUpdatedState(onAlternate)
    val picker = remember { mutableStateOf<PickerState?>(null) }
    val pickerView = androidx.compose.ui.platform.LocalView.current
    val showTranscription = KeyboardViewControllerBase.keyboardMode == KeyboardState.Symbols || KeyboardViewControllerBase.context.letterTranscription == LetterTranscription.On

    // Same rule as the old keyboard's KeyMark: Bitik special letters (type 5) and new letters of other alphabets keep the
    // standard fill and carry a thin outline in the vowel (4) / consonant (5) colour; Bitik vowels (type 4) are just filled.
    val outline: List<Color> = remember(key, isShiftEnabled.value, isSystem, coloringOn, colors) {
        if (key == null || isSystem || !coloringOn || KeyboardViewControllerBase.keyboardMode != KeyboardState.Main) emptyList()
        else {
            val type = if (isShiftEnabled.value) key.backgroundColorIndexUppercase else key.backgroundColorIndexLowercase
            if (type != 4 && type != 5) emptyList()
            else {
                val vowel = Color(com.shoktuk.shoktukkeyboard.keyboard.KeyMark.vivid(colors[4.coerceIn(0, colors.lastIndex)].toArgb()))
                val consonant = Color(com.shoktuk.shoktukkeyboard.keyboard.KeyMark.vivid(colors[5.coerceIn(0, colors.lastIndex)].toArgb()))
                if (KeyboardViewControllerBase.writingSystemState.value == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Bitik) {
                    if (type == 4) emptyList()
                    else {
                        val hint = ((if (isShiftEnabled.value) key.upperCaseRomanization else key.lowerCaseRomanization) ?: "").uppercase().replace("Č", "Ç")
                        if (hint in com.shoktuk.shoktukkeyboard.keyboard.KeyMark.ORANGE_ONLY_SPECIALS) listOf(consonant) else listOf(vowel, consonant)
                    }
                } else listOf(if (type == 4) vowel else consonant)
            }
        }
    }

    val baseBg = if (outline.isNotEmpty()) colors[1.coerceIn(0, colors.lastIndex)] else baseBgRaw

    val previewBg = remember(isHolding.value, key, isShiftEnabled.value, baseBg) {
        if (!isHolding.value || key == null) baseBg
        else {
            val idx = if (isShiftEnabled.value) key.backgroundColorIndexUppercaseHold else key.backgroundColorIndexLowercaseHold
            idx?.let { colors[it.coerceIn(0, colors.lastIndex)] } ?: baseBg
        }
    }

    LaunchedEffect(isHolding.value, showPreview.value) {
        while (isHolding.value && showPreview.value) {
            whilePressing()
            delay(100)
        }
    }

    val density = LocalDensity.current
    val keyFeedback = rememberKeyFeedback()
    var anchorBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    // The key's whole cell (padding included), where the gestures are measured.
    var hitBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    // The gestures sit on the key's whole cell, padding included: the gaps between keys are part of the keys, so no tap falls between two of them.
    val gestureModifier: Modifier = Modifier.then(if (onCursorDrag != null && !repeatOnHold) Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    showPreview.value = true
                    val slop = density.density * 12f
                    val step = density.density * 10f
                    var downX = down.position.x
                    var lastStep = 0
                    var cursorMode = false
                    var cancelled = false
                    while (true) {
                        val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (c.isConsumed) { cancelled = true; break }
                        if (!cursorMode && kotlin.math.abs(c.position.x - downX) > slop) {
                            cursorMode = true
                            downX = c.position.x  // steps count from where the drag began
                            Haptics.longPress(pickerView)
                            CursorDrag.active = true
                        } else if (cursorMode) {
                            val n = ((c.position.x - downX) / step).toInt()
                            if (n != lastStep) { onCursorDrag(n - lastStep); lastStep = n }
                        }
                        if (cursorMode) c.consume()
                        if (!c.pressed) {
                            if (!cursorMode) {
                                val held = c.uptimeMillis - down.uptimeMillis >= 400L
                                if (held) onLongPress() else { keyFeedback(); onKeyPress() }
                            }
                            break
                        }
                    }
                    CursorDrag.active = false
                    showPreview.value = false
                }
            } else if (repeatOnHold) Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    showPreview.value = true
                    val bounds = size
                    // Sound and vibration each follow their own setting, like every other key; a tap deletes on touch, not on release.
                    fun tap() { Haptics.perform(pickerView, android.view.HapticFeedbackConstants.KEYBOARD_TAP) }
                    tap()
                    onKeyPress()
                    var ended = withTimeoutOrNull(400L) { waitForEnd(down.id, bounds) } != null
                    while (!ended) {
                        whilePressing()
                        tap()
                        ended = withTimeoutOrNull(67L) { waitForEnd(down.id, bounds) } != null  // was 100 ms: repeats 1.5 times as fast
                    }
                    showPreview.value = false
                    onPressEnd()
                }
            } else if (usePicker) Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    showPreview.value = true
                    var last = down.position
                    var inBounds = true
                    var ended: String? = null  // "up" / "cancel" once the touch is over before the long press
                    val bounds = size
                    fun open() {
                        val anchor = anchorBounds ?: return
                        val g = pickerGeometry(anchor, pickerView.resources.displayMetrics.widthPixels.toFloat(), altListNow.size, density.density)
                        val cell = hitBounds ?: anchor
                        val origin = Offset(cell.left + last.x, cell.top + last.y)
                        picker.value = PickerState(g, altListNow, altHintsNow, if (opensOnTouch) -1 else 0, origin)
                        GlideKeys.popupOpen = true
                        showPreview.value = false
                        isHolding.value = false
                        if (!opensOnTouch) Haptics.longPress(pickerView)
                    }
                    if (opensOnTouch) open() else {
                        val timedOut = withTimeoutOrNull(250L) {
                            while (true) {
                                val ev = awaitPointerEvent()
                                val c = ev.changes.firstOrNull { it.id == down.id } ?: run { ended = "cancel"; return@withTimeoutOrNull Unit }
                                last = c.position
                                inBounds = c.position.x in 0f..bounds.width.toFloat() && c.position.y in 0f..bounds.height.toFloat()
                                if (c.isConsumed) { ended = "cancel"; return@withTimeoutOrNull Unit }
                                if (!c.pressed) { ended = "up"; return@withTimeoutOrNull Unit }
                                if (!inBounds) { ended = "cancel"; return@withTimeoutOrNull Unit }
                            }
                            @Suppress("UNREACHABLE_CODE") Unit
                        } == null
                        if (!timedOut) {
                            if (ended == "up" && inBounds) { keyFeedback(); com.shoktuk.shoktukkeyboard.bench.TypingBench.measure("onKeyPress") { onKeyPressNow() } }
                            showPreview.value = false
                            return@awaitEachGesture
                        }
                        open()
                    }
                    // The popup is up: dragging picks, letting go types the picked one.
                    while (true) {
                        val ev = awaitPointerEvent()
                        val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                        val st = picker.value ?: break
                        c.consume()
                        last = c.position
                        val cell = hitBounds ?: anchorBounds!!
                        val abs = Offset(cell.left + c.position.x, cell.top + c.position.y)
                        val step = st.moveTo(abs)
                        if (step != st.selected) {
                            picker.value = st.copy(selected = step)
                            Haptics.contextClick(pickerView)
                        }
                        if (!c.pressed) {
                            val chosen = picker.value?.items?.getOrNull(picker.value?.selected ?: -1)
                            picker.value = null
                            if (chosen != null) onAlternateNow(chosen)
                            break
                        }
                    }
                    picker.value = null
                    GlideKeys.popupOpen = false
                    showPreview.value = false
                }
            } else Modifier
                .pointerInput(Unit) {
                // The press is handled right where the finger lifts, in the gesture itself. It used to be detectTapGestures, which hands the press
                // to a coroutine it launches: when the main thread was busy that ran late, and the space key (handled on the spot) overtook the
                // letter typed just before it.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val down = currentEvent.changes.first()
                    showPreview.value = true
                    val bounds = size
                    var released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { waitForRelease(down.id, bounds) }
                    if (released == null) {
                        // Held: the long press fires now, the lift after it still types the key, as before.
                        isHolding.value = true
                        showPreview.value = true
                        onLongPress()
                        released = waitForRelease(down.id, bounds)
                    }
                    if (released) {
                        keyFeedback()
                        onKeyPress()
                    }
                    isHolding.value = false
                    showPreview.value = false
                }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { showPreview.value = true },
                        onDragEnd = { isHolding.value = false; showPreview.value = false },
                        onDragCancel = { isHolding.value = false; showPreview.value = false },
                        onDrag = { _, _ -> })
                })

    Box(
        modifier = modifier
            .offset(x = additionalOffsetX)
            .onGloballyPositioned { hitBounds = it.boundsInWindow() }
            .then(gestureModifier)
            // The key's height includes its top and bottom gap, as in the old keyboard (rows then add up to the same keyboard height).
            .height(keyHeight)
            .padding(
                start = sidePaddingLeft, end = sidePaddingRight, top = KeyboardStyle.keyTopPadding, bottom = KeyboardStyle.keyTopPadding
            )
            .then(if (width != null) Modifier.width(width * scale) else Modifier)
            .onGloballyPositioned { coords ->
                anchorBounds = coords.boundsInWindow()
                // Glide typing reads where the letter keys are.
                if (key != null && !isSystem) {
                    val c = coords.boundsInWindow().center
                    GlideKeys.put(key.id, key.lowercase, c.x, c.y)
                }
            }) {
        if (key != null && !isSystem) androidx.compose.runtime.DisposableEffect(key.id) { onDispose { GlideKeys.remove(key.id) } }
        Surface(color = Color.Transparent, modifier = Modifier
            .matchParentSize()
            .alpha(if (showPreview.value) 0.25f else 1f)
            ) {
            KeyFaceContent(
                textSizeOverride = textSizeOverride,
                emojiSizeOverride = emojiSizeOverride,
                cornerHint = cornerHint,
                dragSource = onCursorDrag != null,
                tamga = tamga,
                icon = icon,
                textColor = effTextColor,
                bg = baseBg,
                outline = outline,
                corner = KeyboardStyle.buttonCornerRadius,
                circular = circular,
                showTranscription = showTranscription,
                hintTop = hintSecondary,
                hintBottom = hintPrimary,
                isSystem = isSystem,
                scale = scale
            )
        }
    }

    picker.value?.let { st ->
        AlternatesPickerPopup(st, textColor = KeyboardStyle.getColor(2), fill = KeyboardStyle.getColor(1), highlight = KeyboardStyle.getColor(4), keyHeight = keyHeight)
    }

    // Who is showing the shared key preview (see [KeyPreviewHost]); a key that is not showing it makes sure it is not left behind.
    val previewOwner = remember { Any() }
    DisposableEffect(previewOwner) { onDispose { KeyPreviewHost.hide(previewOwner) } }
    if (previewOnTap && !(showPreview.value && anchorBounds != null)) SideEffect { KeyPreviewHost.hide(previewOwner) }
    if (showPreview.value && previewOnTap) {
        val anchor = anchorBounds
        val previewText = if (isHolding.value) (tamgaHold ?: tamga) else tamga
        val previewHintBottom = if (isHolding.value) (if (hintHold.isNullOrEmpty()) hintPrimary else hintHold) else hintPrimary
        val gapPx = with(density) { 6.dp.toPx().toInt() }
        val keyHpx = with(density) { keyHeight.toPx().toInt() }

        if (anchor != null) {
            val keyWpx = if (width != null) {
                with(density) { (width * scale).toPx().toInt() }
            } else {
                anchor.width.roundToInt()
            }

            // The preview is drawn by the keyboard itself, over everything (see [KeyPreviewOverlay]). It used to be a Popup, a window of its own that
            // was made, laid out and removed for every key pressed: it took most of the time of a keystroke and made fast typing skip keys.
            val leftPx = anchor.left
            val topPx = (anchor.top - gapPx - keyHpx)
            SideEffect {
                KeyPreviewHost.show(previewOwner, leftPx, topPx) {
                    Box(
                        modifier = Modifier
                            .width(with(density) { keyWpx.toDp() })
                            .height(keyHeight)
                    ) {
                        KeyFaceContent(
                            tamga = previewText,
                            icon = icon,
                            textColor = effTextColor,
                            bg = previewBg,
                            KeyboardStyle.buttonCornerRadius,
                            circular = circular,
                            showTranscription = showTranscription,
                            hintTop = hintSecondary,
                            hintBottom = previewHintBottom,
                            isSystem = isSystem,
                            scale = scale
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .then(if (width != null) Modifier.width(width * scale) else Modifier.fillMaxWidth())
                    .height(keyHeight)
                    .offset(y = (-6).dp)
            ) {
                KeyFaceContent(
                    tamga = previewText,
                    icon = icon,
                    textColor = effTextColor,
                    bg = previewBg,
                    KeyboardStyle.buttonCornerRadius,
                    circular = circular,
                    showTranscription = showTranscription,
                    hintTop = hintSecondary,
                    hintBottom = previewHintBottom,
                    isSystem = isSystem,
                    scale = scale
                )
            }
        }
    }
}

@Composable
private fun KeyFaceContent(
    tamga: String,
    icon: @Composable (() -> Unit)?,
    textColor: Color?,
    bg: Color,
    corner: Dp,
    outline: List<Color> = emptyList(),
    circular: Boolean = false,
    showTranscription: Boolean,
    hintTop: String?,
    hintBottom: String?,
    isSystem: Boolean,
    scale: Float,
    dragSource: Boolean = false,
    textSizeOverride: androidx.compose.ui.unit.TextUnit? = null,
    emojiSizeOverride: androidx.compose.ui.unit.TextUnit? = null,
    cornerHint: String? = null,
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(corner)
    // The old keyboard draws capitals of Latin / Cyrillic a tenth smaller (they look bigger at the same size).
    val ws = KeyboardViewControllerBase.writingSystemState.value
    val capShrink = if (KeyboardViewControllerBase.isCapsState.value &&
        (ws == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Latin || ws == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Kiril)) 1.1f else 1f
    // As in the old keyboard: the hints of the Latin / Cyrillic / Arabic keys sit in the trailing corner (when that setting is on), Bitik's are centred.
    val trailing = com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.hintsOnTrailing && KeyboardViewControllerBase.writingSystemState.value != com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Bitik
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(bg)
            .then(
                if (outline.isEmpty()) Modifier
                else Modifier.keyOutline(outline, corner, circular)
            )
    ) {
        Box(Modifier.fillMaxSize().alpha(if (CursorDrag.labelsHidden) 0f else 1f)) {
        if (icon != null) {
            Box(
                Modifier
                    .size((28 * scale).dp)
                    .align(Alignment.Center)
            ) { icon() }
        } else {
            // The old keyboard's own text size: it scales with the screen width (a system key has its own base), not a fixed 20.
            val appCtx = androidx.compose.ui.platform.LocalContext.current
            val oldStyle = if (isSystem && tamga != "," && tamga != "⹁") com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.getSystemButtonStyle(appCtx)
            else com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.getLetterButtonStyle_Normal(appCtx, showTranscription)
            val mainStyle = KeyboardStyle.buttonFontStyle().copy(fontSize = textSizeOverride ?: KeyboardStyle.nonScaledSp(oldStyle.textSizeSp / capShrink))
            if (emojiSizeOverride != null) {
                val shown = tamga.markDisplay()
                val annotated = androidx.compose.ui.text.buildAnnotatedString {
                    var i = 0
                    while (i < shown.length) {
                        val cp = shown.codePointAt(i); val n = Character.charCount(cp)
                        if (cp >= 0x1F000) withStyle(androidx.compose.ui.text.SpanStyle(fontSize = emojiSizeOverride)) { append(shown.substring(i, i + n)) } else append(shown.substring(i, i + n))
                        i += n
                    }
                }
                ThickText(annotated, textColor ?: Color.Unspecified, mainStyle, Modifier.align(Alignment.Center), stroke = true, noWrap = true)
            } else
            ThickText(AnnotatedString(tamga.markDisplay()), textColor ?: Color.Unspecified, mainStyle, Modifier.align(Alignment.Center), stroke = true, noWrap = textSizeOverride != null)
        }

        if (cornerHint != null) {
            // The other corner when the key's own hint is already there.
            val taken = showTranscription && trailing && !hintTop.isNullOrEmpty()
            Text(
                cornerHint, color = (textColor ?: Color.White).copy(alpha = 0.6f), fontSize = KeyboardStyle.hintFontSize(scale),
                modifier = Modifier.align(if (taken) Alignment.TopStart else Alignment.TopEnd).padding(top = 2.dp, start = 6.dp, end = 6.dp)
            )
        }
        if (showTranscription && !hintTop.isNullOrEmpty() && hintTop != tamga) {
            ThickText(
                hintTop, textColor ?: Color.Unspecified, androidx.compose.ui.text.TextStyle(
                    fontFamily = com.shoktuk.shoktukkeyboard.ui.theme.AppFont, fontSize = KeyboardStyle.hintFontSize(scale) * (1f / capShrink), fontWeight = FontWeight.Bold, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                ), modifier = Modifier.align(if (trailing) Alignment.TopEnd else Alignment.TopCenter).padding(top = 2.dp, end = if (trailing) 6.dp else 0.dp)
            )
        }
        if (showTranscription && !hintBottom.isNullOrEmpty() && hintBottom != tamga) {
            ThickText(
                hintBottom, textColor ?: Color.Unspecified, androidx.compose.ui.text.TextStyle(
                    fontFamily = com.shoktuk.shoktukkeyboard.ui.theme.AppFont, fontSize = KeyboardStyle.hintFontSize(scale) * (1f / capShrink), fontWeight = FontWeight.Bold, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                ), modifier = Modifier.align(if (trailing) Alignment.BottomEnd else Alignment.BottomCenter).padding(bottom = 2.dp, end = if (trailing) 6.dp else 0.dp)
            )
        }
        }
        if (dragSource) {
            val tint = textColor ?: Color.White
            Box(Modifier.fillMaxSize().alpha(if (CursorDrag.active) 0.16f else 0f).background(tint))
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.shoktuk.shoktukkeyboard.R.drawable.ic_drag_all),
                contentDescription = null, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint),
                modifier = Modifier.size(26.dp).align(Alignment.Center).alpha(if (CursorDrag.active) 1f else 0f)
            )
        }
    }
}


/**
 * The old keyboard's key text: filled and stroked by half a pixel, which reads a touch heavier than plain text. [stroke] draws that outline on top
 * of the fill (the hints are bold instead).
 */
@Composable
private fun ThickText(text: String, color: Color, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier, stroke: Boolean = false) =
    ThickText(AnnotatedString(text), color, style, modifier, stroke)

@Composable
private fun ThickText(text: AnnotatedString, color: Color, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier, stroke: Boolean = false, noWrap: Boolean = false) {
    Box(modifier) {
        Text(text = text, color = color, style = style, softWrap = !noWrap, maxLines = if (noWrap) 1 else Int.MAX_VALUE)
        if (stroke) Text(
            text = text, color = color, softWrap = !noWrap, maxLines = if (noWrap) 1 else Int.MAX_VALUE,
            style = style.copy(drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.5f))
        )
    }
}


/** The geometry of a hold popup, worked out once when it opens (the old keyboard's AlternatesPicker rules). */
internal class PickerGeometry(val cell: Float, val direction: Int, val perRow: Int, val rows: Int, val pad: Float, val keyH: Float, val anchor: androidx.compose.ui.geometry.Rect, val cellGap: Float = 0f) {
    val width: Float get() = cell * perRow + 2 * pad
    val height: Float get() = keyH * rows + 2 * pad
    val left: Float get() = anchor.center.x.let { mid -> if (direction > 0) mid - cell / 2f - pad else mid + cell / 2f + pad - width }
    /** The old picker's rows are as tall as a key's whole cell (the key and the gap around it); it hangs from the top of that cell. */
    val top: Float get() = anchor.top - cellGap - keyH * rows - 4 * pad
}

internal fun pickerGeometry(anchor: androidx.compose.ui.geometry.Rect, screenWidth: Float, count: Int, density: Float): PickerGeometry {
    val maxCell = 40 * density
    val minCell = 26 * density
    val margin = 4 * density
    val midX = anchor.center.x
    val rightRoom = screenWidth - midX - margin
    val leftRoom = midX - margin
    val direction = if (rightRoom >= leftRoom) 1 else -1
    val steps = maxOf(count - 0.5f, 1f)
    val room = maxOf(rightRoom, leftRoom)
    val cell = (room / steps).coerceIn(minCell, maxCell)
    val perRow = minOf(count, maxOf((room / cell + 0.51f).toInt(), 1))
    val rows = (count + perRow - 1) / perRow
    val gap = KeyboardStyle.keyTopPadding.value * density
    return PickerGeometry(cell, direction, perRow, rows, 4 * density, anchor.height + 2 * gap, anchor, gap)
}

internal data class PickerState(val g: PickerGeometry, val items: List<String>, val hints: List<String>, val selected: Int, val origin: Offset) {
    /** The cell under the finger (window pixels): sideways from where the hold began, up for the rows above. */
    fun moveTo(p: Offset): Int {
        val column = ((p.x - origin.x) * g.direction / g.cell).roundToInt().coerceIn(0, g.perRow - 1)
        val row = ((origin.y - p.y) / g.keyH).roundToInt().coerceIn(0, g.rows - 1)
        return (row * g.perRow + column).coerceAtMost(items.lastIndex)
    }
}

@Composable
private fun AlternatesPickerPopup(st: PickerState, textColor: Color, fill: Color, highlight: Color, keyHeight: Dp) {
    val density = LocalDensity.current
    val g = st.g
    androidx.compose.ui.window.Popup(
        popupPositionProvider = object : androidx.compose.ui.window.PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize
            ) = androidx.compose.ui.unit.IntOffset(g.left.roundToInt(), g.top.roundToInt())
        },
        properties = androidx.compose.ui.window.PopupProperties(focusable = false, clippingEnabled = false)
    ) {
        Box(
            Modifier
                .width(with(density) { g.width.toDp() })
                .height(with(density) { g.height.toDp() })
                .shadow(6.dp, RoundedCornerShape(12.dp))
                .background(fill, RoundedCornerShape(12.dp))
                .border(1.dp, textColor.copy(alpha = 0.33f), RoundedCornerShape(12.dp))
                .padding(with(density) { g.pad.toDp() })
        ) {
            // Row 0 sits closest to the key; further rows stack above it.
            androidx.compose.foundation.layout.Column {
                for (r in g.rows - 1 downTo 0) {
                    val indices = (r * g.perRow until minOf((r + 1) * g.perRow, st.items.size)).toList()
                    androidx.compose.foundation.layout.Row(
                        Modifier.width(with(density) { (g.cell * g.perRow).toDp() }),
                        horizontalArrangement = if (g.direction > 0) Arrangement.Start else Arrangement.End
                    ) {
                        (if (g.direction > 0) indices else indices.reversed()).forEach { i ->
                            Box(
                                Modifier
                                    .width(with(density) { g.cell.toDp() })
                                    .height(with(density) { g.keyH.toDp() })
                                    .background(if (i == st.selected) highlight else Color.Transparent, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                KeyFaceContent(
                                    tamga = st.items[i], icon = null, textColor = textColor, bg = Color.Transparent, corner = 0.dp,
                                    showTranscription = false, hintTop = null, hintBottom = null, isSystem = false, scale = 1f
                                )
                                val hint = st.hints.getOrNull(i).orEmpty()
                                if (hint.isNotEmpty()) Text(hint, color = textColor, fontSize = 9.sp, maxLines = 1, softWrap = false, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}


/** True when the finger lifts on the key; false when another gesture took it over or it slid off the key. */
private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.waitForRelease(id: androidx.compose.ui.input.pointer.PointerId, bounds: androidx.compose.ui.unit.IntSize): Boolean {
    while (true) {
        val c = awaitPointerEvent().changes.firstOrNull { it.id == id } ?: return false
        if (c.isConsumed) return false
        if (!c.pressed) return true
        if (c.position.x < 0f || c.position.y < 0f || c.position.x > bounds.width || c.position.y > bounds.height) return false
    }
}

/** Returns once the finger is up, taken over by another gesture, or slid off the key. */
private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.waitForEnd(id: androidx.compose.ui.input.pointer.PointerId, bounds: androidx.compose.ui.unit.IntSize) {
    while (true) {
        val c = awaitPointerEvent().changes.firstOrNull { it.id == id } ?: return
        if (c.isConsumed || !c.pressed) return
        if (c.position.x < 0f || c.position.y < 0f || c.position.x > bounds.width || c.position.y > bounds.height) return
    }
}

/**
 * The thin outline of a special letter, as on iOS and in the old keyboard's KeyMarkDrawable: one colour is a plain line; two colours
 * alternate in 10 dp segments around the key with no gaps (a whole number of segments fits the outline, so they close up evenly).
 */
private fun Modifier.keyOutline(colors: List<Color>, corner: Dp, circular: Boolean): Modifier = this.drawBehind {
    val stroke = 1.dp.toPx()
    val half = stroke / 2
    val path = androidx.compose.ui.graphics.Path().apply {
        val box = androidx.compose.ui.geometry.Rect(half, half, size.width - half, size.height - half)
        if (circular) addOval(box)
        else addRoundRect(androidx.compose.ui.geometry.RoundRect(box, androidx.compose.ui.geometry.CornerRadius((corner.toPx() - half).coerceAtLeast(0f))))
    }
    if (colors.size == 1) {
        drawPath(path, colors[0], style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
    } else {
        val measure = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, true) }
        val length = measure.length
        val period0 = colors.size * 10.dp.toPx()
        val scale = if (length > 0f) length / kotlin.math.max(1, (length / period0).roundToInt()) / period0 else 1f
        val dash = 10.dp.toPx() * scale
        val period = colors.size * dash
        colors.forEachIndexed { index, color ->
            val effect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(dash, period - dash), (period - index * dash) % period)
            drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, pathEffect = effect))
        }
    }
}
