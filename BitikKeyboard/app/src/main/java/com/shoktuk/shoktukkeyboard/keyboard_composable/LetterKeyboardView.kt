package com.shoktuk.shoktukkeyboard.keyboard

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

@Composable
fun LetterKeyboardView(
    row1: List<KeyboardKey>,
    row2: List<KeyboardKey>,
    row3: List<KeyboardKey>,
    isShiftEnabled: MutableState<Boolean>,
    onKeyPress: (String) -> Unit,
    onShiftLongPress: () -> Unit = {},
    /** Tab and Return: typed as they are, without switching shift off afterwards. */
    onControlKey: (String) -> Unit = onKeyPress,
    onAlphabetChange: () -> Unit = {}
) {
    if (isTabletLayout()) {
        TabletLetterRows(row1, row2, row3, isShiftEnabled, onKeyPress, onControlKey, onShiftLongPress, onAlphabetChange)
        return
    }

    val keyWidth = KeyboardStyle.keyWidth()
    val gapShrink = letterGapShrink()

    FixedKeyboardRow(keys = row1, keyWidth = keyWidth, onKeyPress = onKeyPress, isShiftEnabled = isShiftEnabled)
    FixedKeyboardRow(keys = row2, keyWidth = keyWidth, onKeyPress = onKeyPress, isShiftEnabled = isShiftEnabled)

    // Arabic has no case: no shift. The first key of the row (the diacritics key) and delete share the free width equally.
    val isArab = KeyboardViewControllerBase.writingSystemState.value == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Arab

    // Bichig has no case: the key where shift would be is the modifiers key (a chooser that opens the moment it is touched).
    val modifiersKey = row3.firstOrNull { it.name == "modifiers" }
    val row3 = row3.filter { it.name != "modifiers" }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {

        // The old keyboard: shift and delete are fixed-width (a little wider than a letter) at the edges, the letters stay centred
        // and the free width sits between them. Arabic keeps its wide diacritics key instead.
        val screenDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.toFloat()
        // Each key also carries its side padding outside its width.
        val padDp = KeyboardStyle.keySidePadding.value * 2f
        val roomDp = (screenDp - row3.size * (keyWidth.value + padDp)) / 2f - padDp - 1f
        val sideKeyWidth = minOf(screenDp * 0.105f, roomDp).coerceAtLeast(30f).dp
        // Measured against the old keyboard: on Cyrillic its shift and delete are 14 / 6 px narrower than this rule gives (at 3x).
        val isKiril = KeyboardViewControllerBase.writingSystemState.value == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Kiril
        val shiftKeyWidth = if (isKiril) sideKeyWidth - 4.67.dp else sideKeyWidth
        val deleteKeyWidth = if (isKiril) sideKeyWidth - 4.67.dp else sideKeyWidth
        if (modifiersKey != null) KeyButton(
            key = modifiersKey,
            width = sideKeyWidth,
            sidePaddingLeft = KeyboardStyle.keySidePadding + 1.33.dp,
            isSystem = false,
            backgroundColorIndex = modifiersKey.backgroundColorIndexLowercase ?: 1,
            previewOnTap = false,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = {},
            onAlternate = { onKeyPress(it) }
        ) else if (!isArab) KeyButton(
            modifier = Modifier,
            width = shiftKeyWidth,
            sidePaddingLeft = KeyboardStyle.keySidePadding + 1.33.dp + (if (isKiril) 0.67.dp else 0.dp),
            icon = {
                AssetIcon(
                    assetPath = if (isShiftEnabled.value) "icons/shiftfilled_icon.png" else "icons/shift_icon.png",
                    tint = KeyboardStyle.getColor(2)
                )
            },
            isSystem = true,
            backgroundColorIndex = 6,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = { isShiftEnabled.value = !isShiftEnabled.value },
            onLongPress = onShiftLongPress
        )

        if (!isArab) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
        row3.forEachIndexed { index, key ->
            val fills = isArab && index == 0
            KeyButton(
                modifier = if (fills) Modifier.weight(1f) else Modifier,
                key = key,
                isSystem = false,
                width = if (fills) null else keyWidth - gapShrink * 2 + 0.33.dp,
                sidePaddingLeft = KeyboardStyle.keySidePadding + gapShrink,
                sidePaddingRight = KeyboardStyle.keySidePadding + gapShrink,
                backgroundColorIndex = if (isShiftEnabled.value) key.backgroundColorIndexUppercase ?: 1 else key.backgroundColorIndexLowercase ?: 1,
                previewOnTap = true,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = {
                    onKeyPress(if (isShiftEnabled.value) key.uppercase else key.lowercase)
                },
                onAlternate = { onKeyPress(it) },
                onLongPress = {
                    val hold = if (isShiftEnabled.value) key.upperCaseHold else key.lowerCaseHold
                    if (hold != null) onKeyPress(hold)
                }
            )
        }

        if (!isArab) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
        KeyButton(
            modifier = if (isArab) Modifier.weight(1f) else Modifier,
            width = if (isArab) null else deleteKeyWidth,
            // Arabic: the old delete key is 12 px narrower than the free width, 6 px on each side.
            sidePaddingLeft = KeyboardStyle.keySidePadding + (if (isArab) 2.dp else 0.dp),
            sidePaddingRight = KeyboardStyle.keySidePadding + (if (isArab) 2.dp else 1.33.dp + (if (isKiril) 0.67.dp else 0.dp)),
            icon = { AssetIcon(assetPath = "icons/delete_icon.png", tint = KeyboardStyle.getColor(2)) },
            isSystem = true,
            backgroundColorIndex = 6,
            isShiftEnabled = isShiftEnabled,
            repeatOnHold = true,
            onKeyPress = { MyKeyboardService.deleteHeld = true; onKeyPress("delete") },
            whilePressing = { MyKeyboardService.deleteHeld = true; onKeyPress("delete") },
            // Auto-capital waits for the release: switching the view mid-hold would end the repeat.
            onPressEnd = { MyKeyboardService.deleteHeld = false; KeyboardViewControllerBase.context.refreshAutoCaps() }
        )
    }
}

@Composable
fun FixedKeyboardRow(
    keys: List<KeyboardKey>,
    keyWidth: Dp,
    onKeyPress: (String) -> Unit,
    isShiftEnabled: MutableState<Boolean>
) {
    val gapShrink = letterGapShrink()
    val keyW = keyWidth - gapShrink * 2 + 0.33.dp
    // The old keyboard widens the first and last key of a row 20dp outward for touch (extendHorizontalHit), except on Cyrillic: the empty
    // margin at the row's ends is part of those keys. Here it is added to their side padding (which is part of the touch area), taken out of the
    // margin that is there, so nothing moves and a full row (no margin) gets none.
    val screenDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    val isKiril = KeyboardViewControllerBase.writingSystemState.value == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Kiril
    val margin = (screenDp - (keyW + (KeyboardStyle.keySidePadding + gapShrink) * 2) * keys.size) / 2
    val extra = if (isKiril) 0.dp else margin.coerceIn(0.dp, 20.dp)
    Row(
        modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.weight(1f, fill = false))
        keys.forEachIndexed { index, key ->
            KeyButton(
                key = key,
                isSystem = false,
                width = keyW,
                sidePaddingLeft = KeyboardStyle.keySidePadding + gapShrink + (if (index == 0) extra else 0.dp),
                sidePaddingRight = KeyboardStyle.keySidePadding + gapShrink + (if (index == keys.lastIndex) extra else 0.dp),
                backgroundColorIndex = if (isShiftEnabled.value) key.backgroundColorIndexUppercase ?: 1 else key.backgroundColorIndexLowercase ?: 1,
                previewOnTap = true,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = {
                    onKeyPress(if (isShiftEnabled.value) key.uppercase else key.lowercase)
                },
                onAlternate = { onKeyPress(it) },
                onLongPress = {
                    val hold = if (isShiftEnabled.value) key.upperCaseHold else key.lowerCaseHold
                    if (hold != null) onKeyPress(hold)
                }
            )
        }
        Spacer(Modifier.weight(1f, fill = false))
    }
}




/** The old keyboard's gap between letter keys: 6dp on a ten-key row, 4dp on an eleven-key row (same pitch, so the keys take the rest). Each side gives/takes this much. */
@Composable
private fun letterGapShrink(): Dp = if (KeyboardViewControllerBase.maxRowElementsCount - 1.25 >= 11) 0.dp else 1.0.dp
