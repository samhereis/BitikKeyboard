package com.shoktuk.shoktukkeyboard.keyboard

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shoktuk.shoktukkeyboard.ui.theme.KeyboardTheme

/*
 * The top row's icons. Their sizes were picked by eye: every drawing is exactly 18 x 18 dp, and the keyboard one is
 * 25 wide, its chip reaching past that (iOS has 20, and 25 for the chat bubbles). Drawings that are not square are stretched to that size by
 * their points, so the lines stay as thick as the others'.
 */

/** How thick the lines of the row's icons are: the same as the gear's. */
internal val topRowStroke = 1.8.dp

/** The width and height of each drawing. */
internal val topRowIconSize = 18.dp

/** The box of a 24 x 24 vector (the gear, the chat bubbles) whose ink, 20 of the 24, is [topRowIconSize]. */
internal val topRowVectorSize = topRowIconSize * 1.2f

/**
 * Line art given as [pathData], whose centre lines span [from], drawn so that the ink fills [modifier]'s size.
 */
@Composable
private fun StretchedLines(pathData: String, from: RectF, tint: Color, modifier: Modifier) {
    Canvas(modifier.requiredSize(topRowIconSize)) {
        val line = topRowStroke.toPx()
        val matrix = Matrix()
        matrix.setRectToRect(from, RectF(line / 2, line / 2, size.width - line / 2, size.height - line / 2), Matrix.ScaleToFit.FILL)
        val path = androidx.core.graphics.PathParser.createPathFromPathData(pathData)
        path.transform(matrix)
        drawPath(path.asComposePath(), tint, style = Stroke(line, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Savables: the star of ic_key_star.xml. */
@Composable
internal fun TopRowStarIcon(tint: Color, modifier: Modifier = Modifier) = StretchedLines(
    "M11.01,5.28Q12,3.2 12.99,5.28L14.19,7.8Q14.7,8.88 15.89,9.03L18.66,9.4Q20.94,9.7 19.27,11.28L17.25,13.2Q16.37,14.02 16.59,15.2" +
        "L17.1,17.94Q17.53,20.2 15.5,19.11L13.05,17.77Q12,17.2 10.95,17.77L8.5,19.11Q6.47,20.2 6.9,17.94L7.41,15.2Q7.63,14.02 6.75,13.2" +
        "L4.73,11.28Q3.06,9.7 5.34,9.4L8.11,9.03Q9.3,8.88 9.81,7.8Z",
    RectF(4.02f, 4.24f, 19.98f, 19.47f), tint, modifier
)

/** Resize: the drag handle between two arrow heads (ic_key_resize.xml). */
@Composable
internal fun TopRowResizeIcon(tint: Color, modifier: Modifier = Modifier) = StretchedLines(
    "M4.5,12H19.5M7.5,7L12,2.8L16.5,7M7.5,17L12,21.2L16.5,17",
    RectF(4.5f, 2.8f, 19.5f, 21.2f), tint, modifier
)

/** Emoji: the picture cut to its ink, so that it is exactly as tall as the other icons whatever the phone's emoji font. */
@Composable
internal fun TopRowEmojiIcon(modifier: Modifier = Modifier) {
    val picture = remember {
        val side = 192
        val whole = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(whole).drawText("\uD83D\uDE00", 32f, 144f, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 128f })
        val pixels = IntArray(side * side).also { whole.getPixels(it, 0, side, 0, 0, side, side) }
        val ink = android.graphics.Rect(side, side, 0, 0)
        for (y in 0 until side) for (x in 0 until side) {
            if (pixels[y * side + x] ushr 24 > 100) ink.set(minOf(ink.left, x), minOf(ink.top, y), maxOf(ink.right, x + 1), maxOf(ink.bottom, y + 1))
        }
        (if (ink.width() > 0 && ink.height() > 0) Bitmap.createBitmap(whole, ink.left, ink.top, ink.width(), ink.height()) else whole).asImageBitmap()
    }
    Image(picture, contentDescription = "\uD83D\uDE00", contentScale = ContentScale.FillBounds, modifier = modifier.requiredSize(topRowIconSize))
}

/**
 * Switch writing system: a keyboard with the current system's [letter] on a chip in its corner, so it is not taken for
 * Auto Bitik's "A". The keyboard is as tall as the other icons; only the chip hangs below the row's bottom line. The
 * gap round the chip and the letter itself are cut out, showing whatever is behind.
 */
@Composable
internal fun TopRowKeyboardIcon(letter: String, tint: Color, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val typeface = KeyboardTheme.bitikTypeface(context)
    // Room for the chip under the icon's 18 dp; moved down by half of that room, the keyboard sits level with the rest.
    val height = 22.5.dp
    Canvas(
        modifier
            .offset(y = (height - topRowIconSize) / 2)
            .requiredSize(28.dp, height)
            .semantics { contentDescription = letter }
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        val u = 1.dp.toPx()
        val half = topRowStroke.toPx() / 2
        val line = Stroke(topRowStroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(tint, Offset(half, half), Size(25 * u - 2 * half, topRowIconSize.toPx() - 2 * half), CornerRadius(3 * u), style = line)
        for (x in floatArrayOf(6.25f, 12.5f, 18.75f)) drawCircle(tint, 1.1f * u, Offset(x * u, 6 * u))
        drawLine(tint, Offset(6.25f * u, 12 * u), Offset(10.6f * u, 12 * u), topRowStroke.toPx(), StrokeCap.Round)
        drawRoundRect(Color.Black, Offset(15.2f * u, 9.7f * u), Size(16 * u, 16 * u), CornerRadius(5 * u), blendMode = BlendMode.Clear)
        drawRoundRect(tint, Offset(16.5f * u, 11 * u), Size(11.5f * u, 11.5f * u), CornerRadius(3.5f * u))

        // The letter, whatever its script, is fitted by its own outline into the middle of the chip.
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 100f
            color = tint.toArgb()
            style = Paint.Style.FILL_AND_STROKE
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        val ink = android.graphics.Rect()
        paint.getTextBounds(letter, 0, letter.length, ink)
        if (ink.isEmpty) return@Canvas
        val scale = minOf(7.6f * u / ink.width(), 7.4f * u / ink.height())
        paint.strokeWidth = 0.45f * u / scale
        drawIntoCanvas {
            val canvas = it.nativeCanvas
            canvas.save()
            canvas.translate(22.25f * u, 16.75f * u)
            canvas.scale(scale, scale)
            canvas.drawText(letter, -ink.exactCenterX(), -ink.exactCenterY(), paint)
            canvas.restore()
        }
    }
}
