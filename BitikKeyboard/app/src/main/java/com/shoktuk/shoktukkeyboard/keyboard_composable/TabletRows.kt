package com.shoktuk.shoktukkeyboard.keyboard

/*
 * The tablet letters page, laid out like Google's keyboard on a tablet: Tab, letters and delete; a side key, letters and Return;
 * shift, letters and shift; then ?123, comma, space, dot and the two cursor keys, with comma and dot where the phone has them.
 * Digits are held on the top letters.
 * Widths are weights: a letter is 1 and every letter row adds up to the same number, so all letters are equally wide.
 * Phones do not use any of this.
 */

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.shoktuk.shoktukkeyboard.keyboard.core.LayoutChoice
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.wordSeparator
import com.shoktuk.shoktukkeyboard.project.data.WordSeparator
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

/** Tablets get their own letters page and bottom row, like the built-in keyboard. */
@Composable
fun isTabletLayout(): Boolean = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 600

private const val DIGITS = "1234567890"
private const val ARABIC_DIGITS = "١٢٣٤٥٦٧٨٩٠"

/** The key with [digits] added to what a hold can pick. Its own hold stays first, so it is still what a plain hold types. */
private fun KeyboardKey.withHeldDigits(digits: List<String>): KeyboardKey = copy(
    lowerCaseAlternates = lowerCaseAlternates.ifEmpty { listOfNotNull(lowerCaseHold) } + digits,
    upperCaseAlternates = upperCaseAlternates.ifEmpty { listOfNotNull(upperCaseHold) } + digits,
    lowerCaseAlternateHints = if (lowerCaseAlternates.isEmpty()) listOfNotNull(lowerCaseHold?.let { lowerCaseHoldHint ?: "" }) else lowerCaseAlternateHints,
    upperCaseAlternateHints = if (upperCaseAlternates.isEmpty()) listOfNotNull(upperCaseHold?.let { upperCaseHoldHint ?: "" }) else upperCaseAlternateHints
)

@Composable
internal fun TabletLetterRows(
    row1: List<KeyboardKey>,
    row2: List<KeyboardKey>,
    row3: List<KeyboardKey>,
    isShiftEnabled: MutableState<Boolean>,
    onKeyPress: (String) -> Unit,
    onControlKey: (String) -> Unit,
    onShiftLongPress: () -> Unit,
    onAlphabetChange: () -> Unit
) {
    val writingSystem = KeyboardViewControllerBase.writingSystemState.value
    val isArab = writingSystem == WritingSystem.Arab
    val hasCase = writingSystem == WritingSystem.Latin || writingSystem == WritingSystem.Kiril
    val capsLocked = KeyboardViewControllerBase.capsLockState
    val canSwitchKeyboard = LayoutChoice.availableWritingSystems(LocalContext.current).size > 1
    val modifiersKey = row3.firstOrNull { it.name == "modifiers" }
    // Arabic: the first key of the row (the diacritics) sits where shift would be.
    val diacritics = if (isArab) row3.firstOrNull() else null
    val letters3 = row3.filter { it !== modifiersKey && it !== diacritics }
    val columns = maxOf(row1.size + 2.38f, row2.size + 2.5f, letters3.size + 4.4f)

    @Composable
    fun RowScope.letter(key: KeyboardKey, weight: Float = 1f, digitIndex: Int = -1) {
        val digit = DIGITS.getOrNull(digitIndex)?.toString()
        val shown = remember(key, digit, isArab) {
            if (digit == null) key
            else key.withHeldDigits(if (isArab) listOf(digit, ARABIC_DIGITS[digitIndex].toString()) else listOf(digit))
        }
        KeyButton(
            modifier = Modifier.weight(weight),
            key = shown,
            cornerHint = digit,
            isSystem = false,
            backgroundColorIndex = if (isShiftEnabled.value) key.backgroundColorIndexUppercase ?: 1 else key.backgroundColorIndexLowercase ?: 1,
            previewOnTap = true,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = { onKeyPress(if (isShiftEnabled.value) key.uppercase else key.lowercase) },
            onAlternate = { onKeyPress(it) },
            onLongPress = {
                val hold = if (isShiftEnabled.value) key.upperCaseHold else key.lowerCaseHold
                if (hold != null) onKeyPress(hold)
            }
        )
    }

    @Composable
    fun RowScope.shift(weight: Float) {
        KeyButton(
            modifier = Modifier.weight(weight),
            icon = {
                AssetIcon(
                    assetPath = if (isShiftEnabled.value) "icons/shiftfilled_icon.png" else "icons/shift_icon.png",
                    tint = KeyboardStyle.getColor(2)
                )
            },
            isSystem = true,
            backgroundColorIndex = 6,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = {
                capsLocked.value = false
                isShiftEnabled.value = !isShiftEnabled.value
            },
            onLongPress = onShiftLongPress
        )
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        val side = (columns - row1.size) / 2f
        KeyButton(
            modifier = Modifier.weight(side),
            title = "⇥",
            isSystem = true,
            backgroundColorIndex = 6,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = { onControlKey("sys\t") }
        )
        row1.forEachIndexed { index, key -> letter(key, digitIndex = index) }
        KeyButton(
            modifier = Modifier.weight(side),
            icon = { AssetIcon(assetPath = "icons/delete_icon.png", tint = KeyboardStyle.getColor(2)) },
            isSystem = true,
            backgroundColorIndex = 6,
            isShiftEnabled = isShiftEnabled,
            repeatOnHold = true,
            onKeyPress = { MyKeyboardService.deleteHeld = true; onKeyPress("delete") },
            whilePressing = { MyKeyboardService.deleteHeld = true; onKeyPress("delete") },
            onPressEnd = { MyKeyboardService.deleteHeld = false; KeyboardViewControllerBase.context.refreshAutoCaps() }
        )
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        val free = columns - row2.size
        val sideWeight = free * 0.42f
        // Caps lock where letters have case; elsewhere the same place goes to the next keyboard.
        when {
            hasCase -> KeyButton(
                modifier = Modifier.weight(sideWeight),
                icon = {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(com.shoktuk.shoktukkeyboard.R.drawable.ic_caps_lock),
                        contentDescription = "Caps lock",
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(KeyboardStyle.getColor(2))
                    )
                },
                isSystem = true,
                backgroundColorIndex = if (capsLocked.value) 4 else 6,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = {
                    val on = !capsLocked.value
                    capsLocked.value = on
                    isShiftEnabled.value = on
                }
            )
            canSwitchKeyboard -> KeyButton(
                modifier = Modifier.weight(sideWeight),
                title = "abc",
                isSystem = true,
                backgroundColorIndex = 6,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = onAlphabetChange
            )
            else -> Spacer(Modifier.weight(sideWeight))
        }
        row2.forEach { letter(it) }
        val enterIcon = com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.enterIconFor(KeyboardViewControllerBase.imeActionState.value)
        KeyButton(
            modifier = Modifier.weight(free - sideWeight),
            title = "",
            icon = { AssetIcon(assetPath = enterIcon, tint = KeyboardStyle.getColor(2)) },
            isSystem = true,
            backgroundColorIndex = 6,
            circular = true,
            isShiftEnabled = isShiftEnabled,
            onCursorDrag = { delta -> KeyboardViewControllerBase.context.moveCursor(delta) },
            onKeyPress = { onControlKey("\n") }
        )
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        // The letters stay put, a wider left side and the right Shift around them.
        val free = columns - letters3.size
        // Arabic and Bichig have no second Shift: their two side keys are alike.
        val noShift = diacritics != null || modifiersKey != null
        val left = if (noShift) free / 2f else (free - 2) * 0.57f
        when {
            diacritics != null -> letter(diacritics, weight = left)
            modifiersKey != null -> KeyButton(
                modifier = Modifier.weight(left),
                key = modifiersKey,
                isSystem = false,
                backgroundColorIndex = modifiersKey.backgroundColorIndexLowercase ?: 1,
                previewOnTap = false,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = {},
                onAlternate = { onKeyPress(it) }
            )
            else -> shift(left)
        }
        letters3.forEach { letter(it) }
        if (noShift) {
            // The question mark takes the right side: a tap types it, a hold "!".
            val ask = if (isArab) "؟" else "?"
            KeyButton(
                modifier = Modifier.weight(free - left),
                title = ask,
                isSystem = true,
                backgroundColorIndex = 1,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = { onKeyPress("sys$ask ") },
                onLongPress = { onKeyPress("sys! ") }
            )
        } else shift(free - left)
    }
}

/** The bottom row under the letters. The system's own bar below it has the hide and keyboard-picker buttons, so there are none here. */
@Composable
internal fun TabletBottomRow(
    isShiftEnabled: MutableState<Boolean>,
    onKeyPress: (String) -> Unit,
    onSwitcherClick: () -> Unit,
    onSwitcherHold: () -> Unit,
    onAdjustCursor: (Int) -> Unit
) {
    val context = LocalContext.current
    val writingSystem = KeyboardViewControllerBase.writingSystemState.value
    val canSwitchKeyboard = LayoutChoice.availableWritingSystems(context).size > 1
    val keyFeedback = rememberKeyFeedback()
    val separator = KeyboardViewControllerBase.context.wordSeparator
    val hasSeparator = writingSystem == WritingSystem.Bitik && separator != WordSeparator.Off

    @Composable
    fun RowScope.symbols(weight: Float) {
        KeyButton(
            modifier = Modifier.weight(weight),
            title = "?123",
            isSystem = true,
            backgroundColorIndex = 6,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = onSwitcherClick,
            onLongPress = onSwitcherHold
        )
    }

    @Composable
    fun RowScope.cursor(title: String, step: Int) {
        KeyButton(
            modifier = Modifier.weight(0.95f),
            title = title,
            isSystem = true,
            backgroundColorIndex = 6,
            isShiftEnabled = isShiftEnabled,
            repeatOnHold = true,
            onKeyPress = { onAdjustCursor(step) },
            whilePressing = { onAdjustCursor(step) }
        )
    }

    Row(Modifier.fillMaxWidth()) {
        symbols(1.45f)
        val comma = commaFor(writingSystem)
        val commaAlt = if (comma == ",") "⹁" else ","
        KeyButton(
            modifier = Modifier.weight(1.45f),
            title = comma,
            isSystem = true,
            backgroundColorIndex = 1,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = { onKeyPress("sys$comma ") },
            onLongPress = { onKeyPress("sys$commaAlt ") }
        )
        SpaceButton(
            // What is left of the letter rows' 12.38 columns.
            modifier = Modifier.weight(if (hasSeparator) 5.13f else 6.13f),
            label = KeyboardViewControllerBase.context.switcherLabel(writingSystem),
            showArrows = canSwitchKeyboard,
            onSpace = { keyFeedback(); onKeyPress("sys ") },
            canSwitchKeyboard = canSwitchKeyboard,
            onCursorMove = onAdjustCursor
        )
        if (hasSeparator) {
            val typed = when (separator) {
                WordSeparator.SpaceBefore -> "⁚ "
                WordSeparator.ArroundSpace -> " ⁚ "
                else -> "⁚"
            }
            KeyButton(
                modifier = Modifier.weight(1f),
                title = "⁚",
                isSystem = true,
                backgroundColorIndex = 1,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = { onKeyPress("sys$typed") },
                onLongPress = { onKeyPress("sys:") },
                onCursorDrag = onAdjustCursor
            )
        }
        val dot = dotKeyFor(writingSystem)
        KeyButton(
            modifier = Modifier.weight(1.45f),
            key = dot,
            isSystem = true,
            backgroundColorIndex = 1,
            isShiftEnabled = isShiftEnabled,
            onKeyPress = { onKeyPress("sys${dot.lowercase} ") },
            onAlternate = { onKeyPress(if (it == "'") "sys$it" else "sys$it ") }
        )
        cursor("◂", -1)
        cursor("▸", 1)
    }
}
