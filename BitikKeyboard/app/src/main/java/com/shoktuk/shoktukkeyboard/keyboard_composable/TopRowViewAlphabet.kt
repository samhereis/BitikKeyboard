package com.shoktuk.shoktukkeyboard.keyboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shoktuk.shoktukkeyboard.ui.theme.ShoktukKeyboardTheme

@Composable
fun TopRowView_Alphabet(
    onAlphabetChange: () -> Unit = {},
    onModeChange: (KeyboardState) -> Unit = {}
) {
    // The suggestion strip of the Latin / Cyrillic / Arabic keyboards is the old keyboard's own View, hosted here: the same
    // cards (the Bitik reading with the aurora, the word completions, "add this word"), the same search.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val heightDp = KeyboardStyle.rowHeight() / 1.5f
    val heightPx = with(density) { heightDp.roundToPx() }
    var buttonsShown by remember { mutableStateOf(true) }
    val tick = KeyboardViewControllerBase.suggestionTick.value

    TopRowFrame(
        alphabetLabel = KeyboardViewControllerBase.alphabetLabelState.value,
        onAlphabetChange = onAlphabetChange,
        onModeChange = onModeChange,
        showButtons = buttonsShown
    ) {
        androidx.compose.ui.viewinterop.AndroidView(
            // The suggestion row and the button row are never both on screen. While the buttons are up this view takes no room and
            // is not drawn: its cards are not clipped, so even a 1 dp view could show them among the buttons.
            modifier = if (buttonsShown) Modifier.width(1.dp).fillMaxHeight().alpha(0f) else Modifier.fillMaxSize(),
            factory = {
                KeyboardViewControllerBase.alphabetHook = { shown -> buttonsShown = shown }
                AlphabetTopRow.onButtonsVisible = KeyboardViewControllerBase.alphabetHook!!
                TopRowParts.lastWordContainer(KeyboardViewControllerBase.context, heightPx, leftToRight = true).also {
                    it.layoutParams = android.view.ViewGroup.LayoutParams(-1, -1)
                }
            },
            update = { strip ->
                tick.hashCode()
                strip.post {
                    val service = KeyboardViewControllerBase.context
                    AlphabetTopRow.updateLastWord(
                        service.currentInputConnection, service.alphabetTranscriber, strip as android.widget.LinearLayout,
                        com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.getSystemButtonStyle(service)
                    )
                }
            })
    }
}

@Preview(name = "TopRowView_Alphabet – Light", showBackground = true)
@Composable
private fun TopRowViewAlphabetPreview_Light() {
    ShoktukKeyboardTheme(darkTheme = false) { TopRowView_Alphabet() }
}

@Preview(name = "TopRowView_Alphabet – Dark", showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TopRowViewAlphabetPreview_Dark() {
    ShoktukKeyboardTheme(darkTheme = true) { TopRowView_Alphabet() }
}
