package com.shoktuk.shoktukkeyboard.keyboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun SymbolKeyboardView(
    onKeyPress: (String) -> Unit,
    isShiftEnabled: MutableState<Boolean>
) {
    val ctx = LocalContext.current
    val row1 = remember { KeyboardSymbols.row1 }
    val row2 = remember { KeyboardSymbols.row2 }
    // The old keyboard's symbol swap: outside Bitik and Arabic the reversed question mark is a plain "?" with nothing under it.
    val ws = KeyboardViewControllerBase.writingSystemState.value
    val row3 = remember(ws) {
        if (ws == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Bitik || ws == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Arab) KeyboardSymbols.row3
        else KeyboardSymbols.row3.map { if (it.name == "?") it.copy(lowercase = "?", uppercase = "?", lowerCaseRomanization = null, upperCaseRomanization = null, lowerCaseHold = null, upperCaseHold = null) else it }
    }

    var freeButtonLeftString by remember { mutableStateOf("🇰🇬") }
    var freeButtonRightString by remember { mutableStateOf("☀️") }

    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    // Same pitch and 6dp gaps as the old keyboard's symbol keys (the keys give 1dp per side to the gap).
    val keyWidth = screenWidth / 11.25f - 2.dp + 0.33.dp
    val gapPad = KeyboardStyle.keySidePadding + 1.dp
    // As on the letters page: the free-button and delete keys are fixed-width at the edges, the free room sits between them and the symbols.
    val sideKeyWidth = screenWidth * 0.105f

    LaunchedEffect(Unit) {
        val p = ctx.getSharedPreferences("keyboard_prefs", android.content.Context.MODE_PRIVATE)
        freeButtonLeftString = p.getString("freeButon_Click", "🇰🇬") ?: "🇰🇬"
        freeButtonRightString = p.getString("freeButon_Hold", "☀️") ?: "☀️"
    }

    Column(verticalArrangement = Arrangement.spacedBy(KeyboardStyle.rowSpacingDp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Spacer(modifier = Modifier.width(0.dp))
            row1.forEach { key ->
                KeyButton(
                    key = key,
                    isSystem = true,
                    width = keyWidth,
                    sidePaddingLeft = gapPad,
                    sidePaddingRight = gapPad,
                    backgroundColorIndex = (if (isShiftEnabled.value) key.backgroundColorIndexUppercase else key.backgroundColorIndexLowercase) ?: 1,
                    isShiftEnabled = isShiftEnabled,
                    onKeyPress = { onKeyPress(if (isShiftEnabled.value) key.uppercase else key.lowercase) },
                    onLongPress = {
                        val item = if (isShiftEnabled.value) key.upperCaseHold else key.lowerCaseHold
                        if (item != null) onKeyPress(item)
                    }
                )
            }
            Spacer(modifier = Modifier.width(0.dp))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Spacer(modifier = Modifier.width(0.dp))
            row2.forEach { key ->
                KeyButton(
                    key = key,
                    isSystem = false,
                    width = keyWidth,
                    sidePaddingLeft = gapPad,
                    sidePaddingRight = gapPad,
                    backgroundColorIndex = (if (isShiftEnabled.value) key.backgroundColorIndexUppercase else key.backgroundColorIndexLowercase) ?: 1,
                    previewOnTap = true,
                    isShiftEnabled = isShiftEnabled,
                    onKeyPress = { onKeyPress(if (isShiftEnabled.value) key.uppercase else key.lowercase) },
                    onLongPress = {
                        val item = if (isShiftEnabled.value) key.upperCaseHold else key.lowerCaseHold
                        if (item != null) onKeyPress(item)
                    }
                )
            }
            Spacer(modifier = Modifier.width(0.dp))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Spacer(modifier = Modifier.width(0.dp))

            KeyButton(
                key = KeyboardKey(
                    name = "kg",
                    lowercase = freeButtonLeftString,
                    lowerCaseHold = freeButtonRightString,
                    uppercase = freeButtonLeftString,
                    upperCaseHold = freeButtonRightString,
                ),
                isSystem = true,
                width = sideKeyWidth,
                sidePaddingLeft = KeyboardStyle.keySidePadding + 1.33.dp,
                backgroundColorIndex = 1,
                previewOnTap = true,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = { onKeyPress(freeButtonLeftString) },
                onLongPress = { onKeyPress(freeButtonRightString) }
            )

            Spacer(modifier = Modifier.weight(1f))

            row3.forEach { key ->
                KeyButton(
                    key = key,
                    isSystem = false,
                    width = keyWidth,
                    sidePaddingLeft = gapPad,
                    sidePaddingRight = gapPad,
                    backgroundColorIndex = (if (isShiftEnabled.value) key.backgroundColorIndexUppercase else key.backgroundColorIndexLowercase) ?: 1,
                    previewOnTap = true,
                    isShiftEnabled = isShiftEnabled,
                    onKeyPress = { onKeyPress(if (isShiftEnabled.value) key.uppercase else key.lowercase) },
                    onLongPress = {
                        val item = if (isShiftEnabled.value) key.upperCaseHold else key.lowerCaseHold
                        if (item != null) onKeyPress(item)
                    }
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            KeyButton(
                icon = { AssetIcon(assetPath = "icons/delete_icon.png", tint = KeyboardStyle.getColor(2)) },
                isSystem = true,
                width = sideKeyWidth,
                sidePaddingRight = KeyboardStyle.keySidePadding + 1.33.dp,
                backgroundColorIndex = 6,
                isShiftEnabled = isShiftEnabled,
                onKeyPress = { onKeyPress("delete") },
                whilePressing = { onKeyPress("delete") }
            )

            Spacer(modifier = Modifier.width(0.dp))
        }
    }
}
