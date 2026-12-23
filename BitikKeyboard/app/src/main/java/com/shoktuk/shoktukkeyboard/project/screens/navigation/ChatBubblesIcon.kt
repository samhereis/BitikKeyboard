package com.shoktuk.shoktukkeyboard.project.screens.navigation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * The Feed's icon in the app's menus: two round chat bubbles, filled like the menu's other icons. The keyboard's top row
 * has the same shape as an outline (ic_key_chat.xml).
 */
val ChatBubblesIcon: ImageVector by lazy {
    val black = SolidColor(Color.Black)
    fun ImageVector.Builder.shape(data: String, line: Float) = addPath(
        pathData = PathParser().parsePathString(data).toNodes(),
        fill = black, stroke = black, strokeLineWidth = line, strokeLineJoin = StrokeJoin.Round
    )
    ImageVector.Builder("ChatBubbles", 24.dp, 24.dp, 24f, 24f)
        // The front bubble, then what shows of the one behind it.
        .shape("M8,3H11.6C14.5,3 16.4,5.1 16.4,8.5C16.4,11.9 14.5,14 11.6,14H8.6L4,17.2C3.6,17.4 3.3,17.2 3.4,16.7L4.2,13C3.4,11.9 3,10.4 3,8.5C3,5.1 5.1,3 8,3Z", 2f)
        .shape("M19.4,9.4C20.9,10.4 21.6,12 21.6,13.9C21.6,15.4 21.1,16.6 20.2,17.5L21,20.7C21.1,21.2 20.8,21.4 20.3,21.2L16.1,19.1H13.8C12.3,19.1 11,18.6 10.1,17.6L11,16.6H12C16.2,16.6 19.2,13.6 19.4,9.4Z", 0.8f)
        .build()
}
