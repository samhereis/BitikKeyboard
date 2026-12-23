package com.shoktuk.shoktukkeyboard.keyboard

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.shoktuk.shoktukkeyboard.emoji.EmojisData
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem
import kotlin.math.absoluteValue

@Composable
fun StandardKeyboardView(
    rowsModel: KeyboardRowsModel,
    onKeyPress: (String) -> Unit,
    onAlphabetChange: () -> Unit = {},
    onModeChange: (KeyboardState) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isShiftEnabled = KeyboardViewControllerBase.isCapsState
    val isSymbolsEnabled = remember { mutableStateOf(false) }
    // Whatever switches shift off ends caps lock with it.
    androidx.compose.runtime.LaunchedEffect(isShiftEnabled.value) {
        if (!isShiftEnabled.value) KeyboardViewControllerBase.capsLockState.value = false
    }

    val keyboardMode = KeyboardViewControllerBase.keyboardModeState.value
    val writingSystem = KeyboardViewControllerBase.writingSystemState.value
    // The resize view draws the space under the keyboard itself.
    val bottomPaddingPx = if (keyboardMode == KeyboardState.Resize) 0 else KeyboardViewControllerBase.bottomPaddingState.value.absoluteValue
    val bottomPaddingDp = with(LocalDensity.current) { bottomPaddingPx.toDp() }

    val hostView = androidx.compose.ui.platform.LocalView.current
    fun goTo(mode: KeyboardState) {
        fun switch() {
            KeyboardViewControllerBase.keyboardMode = mode
            onModeChange(mode)
        }
        if (mode == KeyboardState.Resize && keyboardMode != KeyboardState.Resize) {
            // The resize screen shows the real keyboard without its labels, as the old one did: take its picture first.
            ResizeSnapshot.capture(hostView, bottomPaddingPx) { switch() }
        } else switch()
    }

    var rootOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            // Background first, so the bottom offset / navigation-bar space is painted too instead of showing the app through.
            .background(KeyboardStyle.getColor(0))
            .padding(bottom = bottomPaddingDp)
            .onGloballyPositioned { rootOrigin = it.positionInWindow() }
    ) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(KeyboardStyle.rowSpacingDp)
    ) {
        when (keyboardMode) {
            KeyboardState.Emojis -> {
                EmojisView(
                    onKeyPress = onKeyPress,
                    onABC = {
                        isShiftEnabled.value = false
                        isSymbolsEnabled.value = false
                        KeyboardViewControllerBase.keyboardMode = KeyboardState.Main
                        onModeChange(KeyboardState.Main)
                    },
                    onBackspace = { onKeyPress("delete") },
                    emojiByType = EmojisData.defaultCategories()
                )
            }

            KeyboardState.Resize -> ResizeModeView(onDone = { goTo(KeyboardState.Main) })

            KeyboardState.Settings -> {
                // The same settings panel the old keyboard shows, one keyboard high.
                val height = KeyboardStyle.rowHeight() * 4 + KeyboardStyle.rowHeight() / 1.5f
                Box(Modifier.fillMaxWidth().height(height)) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.shoktuk.shoktukkeyboard.project.screens.settings.LocalInlinePickers provides true
                    ) { KeyboardSettingsPanel(onClose = { goTo(KeyboardState.Main) }) }
                }
            }

            KeyboardState.SavedStrings -> {
                SavedStringsView(
                    stringsInit = emptyList(),
                    onKeyPress = onKeyPress,
                    onBack = { goTo(KeyboardState.Main) },
                    modifier = Modifier.fillMaxWidth()
                )

                BottomRowView(
                    onAdjustCursor = { KeyboardViewControllerBase.context.moveCursor(it) },
                    onAlphabetChange = onAlphabetChange,
                    isSymbolsEnabled = isSymbolsEnabled,
                    isShiftEnabled = isShiftEnabled,
                    onKeyPress = onKeyPress,
                    onSwitcherClick = {
                        KeyboardViewControllerBase.keyboardMode = KeyboardState.Main
                        onModeChange(KeyboardState.Main)
                    },
                    onSwitcherHold = {
                        KeyboardViewControllerBase.keyboardMode = KeyboardState.Main
                        onModeChange(KeyboardState.Main)
                    }
                )
            }

            else -> {
                if (writingSystem == WritingSystem.Bitik) {
                    Box(Modifier.alpha(if (CursorDrag.labelsHidden) 0f else 1f)) { TopRowView(onAlphabetChange = onAlphabetChange, onModeChange = ::goTo) }
                } else {
                    Box(Modifier.alpha(if (CursorDrag.labelsHidden) 0f else 1f)) { TopRowView_Alphabet(onAlphabetChange = onAlphabetChange, onModeChange = ::goTo) }
                }

                key(KeyboardViewControllerBase.reloadGenerationState.value) {
                    if (keyboardMode == KeyboardState.Symbols || isSymbolsEnabled.value) {
                        SymbolKeyboardView(
                            onKeyPress = onKeyPress,
                            isShiftEnabled = isShiftEnabled
                        )
                    } else {
                        Column(Modifier.glideTyping(enabled = com.shoktuk.shoktukkeyboard.keyboard.core.GlideCore.supports(writingSystem))) {
                        LetterKeyboardView(
                            row1 = rowsModel.row1,
                            row2 = rowsModel.row2,
                            row3 = rowsModel.row3,
                            isShiftEnabled = isShiftEnabled,
                            onKeyPress = { key ->
                                onKeyPress(key)
                                if (KeyboardViewControllerBase.autoDisableShift && !KeyboardViewControllerBase.capsLockState.value &&
                                    !key.startsWith("sys") && key != "delete"
                                ) {
                                    isShiftEnabled.value = false
                                }
                            },
                            onShiftLongPress = {
                                KeyboardViewControllerBase.keyboardMode = KeyboardState.SavedStrings
                                onModeChange(KeyboardState.SavedStrings)
                            },
                            onControlKey = onKeyPress,
                            onAlphabetChange = onAlphabetChange
                        )
                        }
                    }
                }

                BottomRowView(
                    onAdjustCursor = { KeyboardViewControllerBase.context.moveCursor(it) },
                    onAlphabetChange = onAlphabetChange,
                    isSymbolsEnabled = isSymbolsEnabled,
                    isShiftEnabled = isShiftEnabled,
                    onKeyPress = onKeyPress,
                    onSwitcherClick = {
                        val newSymbols = !isSymbolsEnabled.value
                        isSymbolsEnabled.value = newSymbols
                        val newMode = if (newSymbols) KeyboardState.Symbols else KeyboardState.Main
                        KeyboardViewControllerBase.keyboardMode = newMode
                        onModeChange(newMode)
                    },
                    onSwitcherHold = {
                        KeyboardViewControllerBase.keyboardMode = KeyboardState.Emojis
                        onModeChange(KeyboardState.Emojis)
                    }
                )
            }
        }
    }
    KeyPreviewOverlay(rootOrigin)
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
fun StandardKeyboardViewPreview() {
    val rows = KeyboardRowsModel()
    MaterialTheme {
        Column(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            StandardKeyboardView(rowsModel = rows, onKeyPress = {})
        }
    }
}
