package com.shoktuk.shoktukkeyboard.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shoktuk.shoktukkeyboard.R

/**
 * Balsamiq Sans, the font of all Latin and Cyrillic text. It is set here for the whole theme, so a screen names no
 * font; what it lacks (Arabic, Old Turkic, emoji) comes from the system fonts by itself. Only a `TextStyle(...)` built
 * from nothing has to name it.
 */
val AppFont = FontFamily(
    Font(R.font.balsamiq_sans_regular),
    Font(R.font.balsamiq_sans_bold, FontWeight.Bold),
    Font(R.font.balsamiq_sans_italic, style = FontStyle.Italic),
    Font(R.font.balsamiq_sans_bold_italic, FontWeight.Bold, FontStyle.Italic)
)

private val standard = Typography()

val Typography = Typography(
    displayLarge = standard.displayLarge.copy(fontFamily = AppFont),
    displayMedium = standard.displayMedium.copy(fontFamily = AppFont),
    displaySmall = standard.displaySmall.copy(fontFamily = AppFont),
    headlineLarge = standard.headlineLarge.copy(fontFamily = AppFont),
    headlineMedium = standard.headlineMedium.copy(fontFamily = AppFont),
    headlineSmall = standard.headlineSmall.copy(fontFamily = AppFont),
    titleLarge = standard.titleLarge.copy(fontFamily = AppFont),
    titleMedium = standard.titleMedium.copy(fontFamily = AppFont),
    titleSmall = standard.titleSmall.copy(fontFamily = AppFont),
    bodyLarge = TextStyle(
        fontFamily = AppFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = standard.bodyMedium.copy(fontFamily = AppFont),
    bodySmall = standard.bodySmall.copy(fontFamily = AppFont),
    labelLarge = standard.labelLarge.copy(fontFamily = AppFont),
    labelMedium = standard.labelMedium.copy(fontFamily = AppFont),
    labelSmall = standard.labelSmall.copy(fontFamily = AppFont)
)
