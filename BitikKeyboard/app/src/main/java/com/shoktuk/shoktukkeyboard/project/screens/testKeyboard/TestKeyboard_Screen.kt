package com.shoktuk.shoktukkeyboard.project.screens.testKeyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import com.shoktuk.shoktukkeyboard.suggestions.ScriptConverter
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.BrightnessSlider
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import com.shoktuk.shoktukkeyboard.R
import com.shoktuk.shoktukkeyboard.keyboard.onSettingChanged
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.bottomOffset
import com.shoktuk.shoktukkeyboard.project.data.SettingsManager.keyboardHeightSetting
import com.shoktuk.shoktukkeyboard.project.screens.settings.SliderSetting
import com.shoktuk.shoktukkeyboard.project.systems.localization.Loc_Settings

private val oldUyghurRuns = Regex("""[\x{10F70}-\x{10F89}]+""")
private val oldUyghurTypeface = SpanStyle(fontFamily = FontFamily(Font(R.font.noto_serif_old_uyghur)))
private val testKeyboardFontFallback = VisualTransformation { input ->
    // The Bitik comma (U+2E41) is in neither of the fonts, so it would show as nothing: draw it as the ordinary comma (same length, the text stays as typed).
    val styled = buildAnnotatedString {
        append(input.text.replace('\u2E41', ','))
        oldUyghurRuns.findAll(input.text).forEach { run ->
            addStyle(oldUyghurTypeface, run.range.first, run.range.last + 1)
        }
    }
    TransformedText(styled, OffsetMapping.Identity)
}

/** One slider squeezed into a single line: label (with the standard value beside it), slider with a mark at the standard value that it snaps to, value (tap it to put the standard back). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactSlider(label: String, value: Int, range: ClosedFloatingPointRange<Float>, default: Int, onChange: (Int) -> Unit) {
    val markColor = MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.width(150.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            Text("  ·  $default", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline, maxLines = 1)
        }
        Box(Modifier.weight(1f)) {
            Slider(value = value.toFloat(), onValueChange = { onChange(com.shoktuk.shoktukkeyboard.project.screens.settings.snapToDefault(it.roundToInt(), default, range)) }, valueRange = range, thumb = { SliderDefaults.TickSize })
            Canvas(Modifier.matchParentSize()) {
                val fraction = (default - range.start) / (range.endInclusive - range.start)
                val x = fraction.coerceIn(0f, 1f) * size.width
                drawLine(markColor, Offset(x, size.height * 0.2f), Offset(x, size.height * 0.8f), strokeWidth = 2.dp.toPx())
            }
        }
        Text(
            value.toString(), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End,
            modifier = Modifier.width(40.dp).clickable { onChange(default) }
        )
    }
}

/** One result row: the script's name above, the text below (hold to select, tap to copy). */
@Composable
private fun ResultRow(label: String, text: String, font: FontFamily?, rtl: Boolean = false) {
    val clipboard = LocalClipboardManager.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
            .clickable(enabled = text.isNotEmpty()) { clipboard.setText(AnnotatedString(text)) }.padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        CompositionLocalProvider(LocalLayoutDirection provides (if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr)) {
            Text(
                text.ifEmpty { " " }, fontFamily = font, fontSize = 20.sp, modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start,
            )
        }
    }
}

/** A row where a letter with two readings shows both, one above the other (the same two floors as the keyboard's reading card). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FloorsRow(label: String, main: String, alt: String) {
    val clipboard = LocalClipboardManager.current
    val size = 20.sp
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
            .clickable(enabled = main.isNotEmpty()) { clipboard.setText(AnnotatedString(main)) }.padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (main.isEmpty()) { Text(" ", fontSize = size); return@Column }
        val altText = if (alt.length == main.length) alt else main
        // Lines, then words (a word never breaks in the middle), then letters.
        var index = 0
        for (line in main.split("\n")) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (word in line.split(" ")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Whole characters, not UTF-16 units: an emoji (a surrogate pair, maybe with a tone and joiners) must not be split.
                        val breaks = java.text.BreakIterator.getCharacterInstance()
                        breaks.setText(word)
                        var start = breaks.first()
                        var end = breaks.next()
                        while (end != java.text.BreakIterator.DONE) {
                            val letter = word.substring(start, end)
                            val other = altText.substring(index + start, index + end)
                            if (other == letter) Text(letter, fontSize = size)
                            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(other, fontSize = size / 2, lineHeight = size / 2)
                                Text(letter, fontSize = size / 2, lineHeight = size / 2)
                            }
                            start = end
                            end = breaks.next()
                        }
                    }
                    index += word.length + 1
                }
            }
            // `index` already stepped over the line's trailing separator (the space after the last word stands for the new line).
        }
    }
}

/** A text transcriptor: whatever is typed (in any script) is shown in Bitik on top, then Latin, Arabic and Cyrillic below. */
@Composable
fun TestKeyboard_Screen() {
    val context = LocalContext.current

    var field by remember { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(com.shoktuk.shoktukkeyboard.MainActivity.screenshotText ?: "")) }
    val text = field.text
    var buttonHeight by remember(com.shoktuk.shoktukkeyboard.project.data.ResizeSync.tick) { mutableStateOf(context.keyboardHeightSetting) }
    var bottomOffset by remember(com.shoktuk.shoktukkeyboard.project.data.ResizeSync.tick) { mutableStateOf(context.bottomOffset) }
    var result by remember { mutableStateOf(ScriptConverter.Result("", "", "", "")) }
    // The words the input has rewritten in Bitik, as they were typed.
    var typedWords by remember { mutableStateOf(emptyMap<String, String>()) }

    // The conversion runs off the main thread, a moment after the last key.
    // A setting changed meanwhile (the keyboard's quick settings, say): the rows are read again with it.
    var settingsVersion by remember { mutableStateOf(0) }
    DisposableEffect(Unit) {
        val prefs = context.getSharedPreferences("settings_prefs", android.content.Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> settingsVersion++ }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LaunchedEffect(text, settingsVersion) {
        delay(120)
        result = withContext(Dispatchers.Default) { ScriptConverter.convertAsTyped(context, text, typedWords) }
    }

    val zamanchak = remember { FontFamily(Font(R.font.zamanchak)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CompactSlider(Loc_Settings.buttonHeight.localizedTitle(context), buttonHeight, 30f..230f, com.shoktuk.shoktukkeyboard.project.data.SettingsManager.DEFAULT_KEYBOARD_HEIGHT_SETTING) {
            buttonHeight = it
            context.keyboardHeightSetting = buttonHeight
            onSettingChanged.invokeDebounced()
        }
        CompactSlider(Loc_Settings.bottomOffset.localizedTitle(context), bottomOffset, -200f..200f, com.shoktuk.shoktukkeyboard.project.data.SettingsManager.DEFAULT_BOTTOM_OFFSET) {
            bottomOffset = it
            context.bottomOffset = bottomOffset
            onSettingChanged.invokeDebounced()
        }

        // The input is the Bitik row itself: whatever is typed turns into Bitik word by word.
        Column(
            Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("Bitik", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.text.BasicTextField(
                value = field,
                onValueChange = { newValue ->
                    val (normalized, words) = ScriptConverter.bitikNormalized(context, newValue.text, typedWords)
                    typedWords = if (newValue.text.isEmpty()) emptyMap() else words
                    // A word that turned into Bitik changes the text's length: the cursor goes to the end, where the typing is.
                    field = if (normalized == newValue.text) newValue
                    else androidx.compose.ui.text.input.TextFieldValue(normalized, androidx.compose.ui.text.TextRange(normalized.length))
                },
                visualTransformation = testKeyboardFontFallback,
                textStyle = LocalTextStyle.current.copy(
                    fontFamily = zamanchak, fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface,
                    textDirection = androidx.compose.ui.text.style.TextDirection.Content
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp, max = 140.dp)
            )
        }

        FloorsRow("Latin", result.latin, result.latinAlt)
        ResultRow("العربية", result.arabic, null, rtl = true)
        FloorsRow("Кирилл", result.cyrillic, result.cyrillicAlt)
    }
}

@Preview(showBackground = true)
@Composable
fun TestKeyboard_ScreenPreview() {
    TestKeyboard_Screen()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResponsibleSearchBar(modifier: Modifier = Modifier) {
    val isKeyboardVisible = WindowInsets.isImeVisible
    var query by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(Color.Black) }
    var showPicker by remember { mutableStateOf(false) }
    val controller = rememberColorPickerController()

    Row(
        modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(4.dp, CircleShape)
                .background(selectedColor, CircleShape)
                .border(2.dp, Color.White, CircleShape)
                .clickable { showPicker = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Palette, contentDescription = null, tint = if (selectedColor.luminance() < 0.5f) Color.White else Color.Black
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .weight(1f)
                .shadow(4.dp, RoundedCornerShape(28.dp)),
            placeholder = { Text("Search...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            shape = RoundedCornerShape(28.dp),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = selectedColor),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            )
        )
    }

    if (showPicker) {
        ModalBottomSheet(onDismissRequest = { showPicker = false }) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Text Color", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(20.dp))

                HsvColorPicker(
                    modifier = Modifier.size(250.dp), controller = controller, onColorChanged = { envelope -> selectedColor = envelope.color })

                BrightnessSlider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                        .height(35.dp), controller = controller
                )

                Button(
                    onClick = { showPicker = false }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Done")
                }
            }
        }
    }
}

fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue
