package com.shoktuk.shoktukkeyboard.keyboard

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    additionalOffsetX: Dp = 0.dp
) {
    val coloringOn = KeyboardViewControllerBase.context.coloring == Coloring.On || isSystem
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

    Box(
        modifier = modifier
            .offset(x = additionalOffsetX)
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
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    showPreview.value = true
                    val released = try {
                        tryAwaitRelease()
                    } catch (_: Throwable) {
                        false
                    }
                    if (released) {
                        keyFeedback()
                        onKeyPress()
                    }
                    isHolding.value = false
                    showPreview.value = false
                }, onLongPress = {
                    isHolding.value = true
                    showPreview.value = true
                    onLongPress()
                })
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { showPreview.value = true },
                    onDragEnd = { isHolding.value = false; showPreview.value = false },
                    onDragCancel = { isHolding.value = false; showPreview.value = false },
                    onDrag = { _, _ -> })
            }) {
            KeyFaceContent(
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

            androidx.compose.ui.window.Popup(
                popupPositionProvider = object : androidx.compose.ui.window.PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: androidx.compose.ui.unit.IntRect,
                        windowSize: androidx.compose.ui.unit.IntSize,
                        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                        popupContentSize: androidx.compose.ui.unit.IntSize
                    ) = androidx.compose.ui.unit.IntOffset(
                        x = anchor.left.roundToInt(), y = (anchor.top - gapPx - keyHpx).roundToInt()
                    )
                }, properties = androidx.compose.ui.window.PopupProperties(
                    focusable = false, clippingEnabled = false
                ), onDismissRequest = { showPreview.value = false }) {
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
                else if (outline.size == 1) Modifier.border(1.dp, outline[0], shape)
                else Modifier.border(
                    1.dp, androidx.compose.ui.graphics.Brush.sweepGradient(
                        0f to outline[0], 0.5f to outline[0], 0.5f to outline[1], 1f to outline[1]
                    ), shape
                )
            )
    ) {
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
            val mainStyle = KeyboardStyle.buttonFontStyle().copy(fontSize = KeyboardStyle.nonScaledSp(oldStyle.textSizeSp / capShrink))
            ThickText(tamga.markDisplay(), textColor ?: Color.Unspecified, mainStyle, Modifier.align(Alignment.Center), stroke = true)
        }

        if (showTranscription && !hintTop.isNullOrEmpty() && hintTop != tamga) {
            ThickText(
                hintTop, textColor ?: Color.Unspecified, androidx.compose.ui.text.TextStyle(
                    fontSize = KeyboardStyle.hintFontSize(scale) * (1f / capShrink), fontWeight = FontWeight.Bold, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                ), modifier = Modifier.align(if (trailing) Alignment.TopEnd else Alignment.TopCenter).padding(top = 2.dp, end = if (trailing) 6.dp else 0.dp)
            )
        }
        if (showTranscription && !hintBottom.isNullOrEmpty() && hintBottom != tamga) {
            ThickText(
                hintBottom, textColor ?: Color.Unspecified, androidx.compose.ui.text.TextStyle(
                    fontSize = KeyboardStyle.hintFontSize(scale) * (1f / capShrink), fontWeight = FontWeight.Bold, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                ), modifier = Modifier.align(if (trailing) Alignment.BottomEnd else Alignment.BottomCenter).padding(bottom = 2.dp, end = if (trailing) 6.dp else 0.dp)
            )
        }
    }
}


/**
 * The old keyboard's key text: filled and stroked by half a pixel, which reads a touch heavier than plain text. [stroke] draws that outline on top
 * of the fill (the hints are bold instead).
 */
@Composable
private fun ThickText(text: String, color: Color, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier, stroke: Boolean = false) {
    Box(modifier) {
        Text(text = text, color = color, style = style)
        if (stroke) Text(
            text = text, color = color,
            style = style.copy(drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.5f))
        )
    }
}
