package com.shoktuk.shoktukkeyboard.keyboard

import android.content.Context
import localized
import android.content.Intent
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.MainActivity
import com.shoktuk.shoktukkeyboard.project.data.SettingScreens
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The old keyboard's savables view: its own header (back arrow, "Aa" size slider, Edit) in place of the usual top bar,
 * then the chips on a three-key-high scroll area, in the current alphabet's saved strings.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SavedStringsView(
    stringsInit: List<String>,
    onKeyPress: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val keyFeedback = rememberKeyFeedback()
    val system = KeyboardViewControllerBase.writingSystemState.value
    var strings by remember(system) { mutableStateOf(stringsInit) }
    val minSp = 11
    val maxSp = 28
    var textSp by remember { mutableStateOf(with(com.shoktuk.shoktukkeyboard.project.data.SettingsManager) { ctx.savedStringsTextSize }.coerceIn(minSp, maxSp).toFloat()) }

    LaunchedEffect(system) {
        strings = withContext(Dispatchers.IO) { com.shoktuk.shoktukkeyboard.project.screens.settings.loadSavedStrings(ctx, system) }
    }

    val accent = androidx.compose.ui.graphics.Color(com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.getColorInt(4))
    val ink = androidx.compose.ui.graphics.Color(com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.getColorInt(2))
    val chipShape = RoundedCornerShape(10.dp)

    Column(modifier = modifier.background(androidx.compose.ui.graphics.Color(com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.containerBg()))) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).padding(start = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.shoktuk.shoktukkeyboard.R.drawable.ic_arrow_back),
                contentDescription = "Back",
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ink),
                modifier = Modifier.size(48.dp).clickable { keyFeedback(); onBack() }.padding(12.dp)
            )
            Text("Aa", color = ink.copy(alpha = 0.6f), fontSize = 14.sp)
            androidx.compose.material3.Slider(
                value = textSp,
                onValueChange = { textSp = it.toInt().toFloat() },
                onValueChangeFinished = { with(com.shoktuk.shoktukkeyboard.project.data.SettingsManager) { ctx.savedStringsTextSize = textSp.toInt() } },
                valueRange = minSp.toFloat()..maxSp.toFloat(),
                colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = ink.copy(alpha = 0.2f)),
                thumb = { Box(Modifier.size(13.dp).background(accent, CircleShape)) },
                track = { state ->
                    val frac = (state.value - state.valueRange.start) / (state.valueRange.endInclusive - state.valueRange.start)
                    Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(ink.copy(alpha = 0.2f))) {
                        Box(Modifier.fillMaxWidth(frac).height(3.dp).background(accent))
                    }
                },
                modifier = Modifier.weight(1f).padding(start = 12.dp, end = 17.dp)
            )
            Text(
                "✎  " + editTitle(ctx),
                color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(accent.copy(alpha = 0.25f))
                    .clickable { keyFeedback(); openSavedStringsEditor(ctx) }
                    .padding(horizontal = 13.dp, vertical = 4.dp)
            )
        }

        Box(modifier = Modifier.fillMaxWidth().height(KeyboardStyle.rowHeight() * 3).verticalScroll(rememberScrollState())) {
            if (strings.isEmpty()) {
                Text(
                    "𐰀𐰯𐰘, 𐰅𐰲 𐰤𐰼𐰾𐰅 𐰳𐰹 𐰅𐰚𐰤 🥸", color = androidx.compose.ui.graphics.Color(com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme.getColorInt(3)),
                    fontFamily = KeyboardStyle.bitikFontFamily(),
                    modifier = Modifier.fillMaxWidth().height(KeyboardStyle.rowHeight()).wrapContentHeight(Alignment.CenterVertically),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            } else {
                FlowLayout(horizontalSpacing = 8.dp, verticalSpacing = 8.dp, modifier = Modifier.padding(4.dp)) {
                    strings.forEach { item ->
                        Text(
                            text = item,
                            maxLines = 1,
                            color = ink,
                            fontSize = textSp.sp,
                            fontFamily = if (system == com.shoktuk.shoktukkeyboard.project.data.WritingSystem.Bitik) KeyboardStyle.bitikFontFamily() else null,
                            modifier = Modifier
                                .clip(chipShape)
                                .background(accent.copy(alpha = 0.25f))
                                .border(1.dp, accent.copy(alpha = 0.55f), chipShape)
                                .clickable { keyFeedback(); onKeyPress(item) }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun editTitle(context: Context): String = "themeEdit".localized("settings", context)

private fun openSavedStringsEditor(context: Context) {
    val intent = Intent(context, MainActivity::class.java)
        .putExtra(MainActivity.EXTRA_DESTINATION, SettingScreens.SavedStrings.id)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    context.startActivity(intent)
}

@Composable
fun FlowLayout(
    horizontalSpacing: Dp = 0.dp, verticalSpacing: Dp = 0.dp, modifier: Modifier = Modifier, content: @Composable () -> Unit
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        with(this) {
            val h = horizontalSpacing.roundToPx()
            val v = verticalSpacing.roundToPx()
            val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
            val maxWidth = constraints.maxWidth
            var x = 0
            var y = 0
            var lineHeight = 0
            val positions = ArrayList<androidx.compose.ui.unit.IntOffset>(placeables.size)
            placeables.forEachIndexed { i, p ->
                if (x > 0 && x + p.width > maxWidth) {
                    x = 0
                    y += lineHeight + v
                    lineHeight = 0
                }
                positions.add(androidx.compose.ui.unit.IntOffset(x, y))
                x += p.width
                if (i != placeables.lastIndex) x += h
                if (p.height > lineHeight) lineHeight = p.height
            }
            val w = if (maxWidth != Int.MAX_VALUE) maxWidth else x
            val hTotal = y + lineHeight
            layout(w, hTotal) {
                placeables.forEachIndexed { i, p ->
                    val pos = positions[i]
                    p.place(pos.x, pos.y)
                }
            }
        }
    }
}
