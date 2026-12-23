package com.shoktuk.shoktukkeyboard.project.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** [value], or the standard one when [value] comes close to it (within 3 % of the slider's length). */
fun snapToDefault(value: Int, default: Int?, range: ClosedFloatingPointRange<Float>): Int =
    if (default != null && kotlin.math.abs(value - default) <= (range.endInclusive - range.start) * 0.03f) default else value

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SliderSetting(
    label: String, value: Int, valueRange: ClosedFloatingPointRange<Float>, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier,
    /** When set, a small mark on the track and a note beside the label show where the standard value is, and the slider snaps to it when close. */
    defaultValue: Int? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), tonalElevation = 0.dp, shadowElevation = 0.dp, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically
        ) {

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (defaultValue != null) {
                        Text(
                            text = "  ·  " + defaultValue, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                val markColor = MaterialTheme.colorScheme.primary
                Box {
                    Slider(value = value.toFloat(), onValueChange = { new -> snapToDefault(new.toInt(), defaultValue, valueRange).let { if (it != value) onValueChange(it) } }, valueRange = valueRange, thumb = {
                        SliderDefaults.TickSize
                    })
                    if (defaultValue != null) {
                        Canvas(Modifier.matchParentSize()) {
                            val fraction = (defaultValue - valueRange.start) / (valueRange.endInclusive - valueRange.start)
                            val x = fraction.coerceIn(0f, 1f) * size.width
                            drawLine(markColor, Offset(x, size.height * 0.2f), Offset(x, size.height * 0.8f), strokeWidth = 2.dp.toPx())
                        }
                    }
                }
            }

            Text(
                text = value.toString(), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SliderSettingPreview() {
    var v by remember { mutableStateOf(50) }

    MaterialTheme {
        Column(Modifier.padding(16.dp)) {
            SliderSetting(
                label = "Keyboard Size", value = v, valueRange = 0f..100f, onValueChange = { v = it })
        }
    }
}