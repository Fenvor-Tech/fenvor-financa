package fenvor.financa.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

private const val MarkWidth = 939f
private const val MarkHeight = 1002f
private val FenvorBlue = Color(0xFF008CFF)

/**
 * The Fenvor hexagon ring in four pieces, traced from the logo in a 939×1002 box: top left and top
 * right (white), bottom left and bottom right (blue). The launcher icon and the splash
 * (res/drawable/ic_launcher_*.xml, fenvor_splash.xml) repeat these points.
 */
private val Pieces = listOf(
    floatArrayOf(0f, 248f, 449f, 0f, 449f, 204f, 200f, 340f, 200f, 546f, 0f, 432f),
    floatArrayOf(490f, 0f, 939f, 248f, 939f, 546f, 736f, 434f, 736f, 342f, 490f, 204f),
    floatArrayOf(0f, 484f, 200f, 595f, 200f, 667f, 449f, 802f, 449f, 1002f, 0f, 751f),
    floatArrayOf(736f, 484f, 939f, 595f, 939f, 751f, 490f, 1002f, 490f, 802f, 736f, 668f),
)

private fun piece(points: FloatArray, origin: Offset, scale: Float) = Path().apply {
    moveTo(origin.x + points[0] * scale, origin.y + points[1] * scale)
    for (i in 2 until points.size step 2) lineTo(origin.x + points[i] * scale, origin.y + points[i + 1] * scale)
    close()
}

/**
 * The Fenvor logo in full color; its width follows from the height. [spread] pushes the four
 * pieces apart (0 = closed, 1 = a tenth of the height outward), for the loading screen.
 */
@Composable
fun FenvorLogo(modifier: Modifier = Modifier, spread: () -> Float = { 0f }) {
    Canvas(modifier.aspectRatio(MarkWidth / MarkHeight)) {
        val scale = size.height / MarkHeight
        val shift = spread() * size.height * 0.1f
        val outline = Stroke(22f * scale, join = StrokeJoin.Round)
        Pieces.forEachIndexed { i, points ->
            val path = piece(points, Offset(if (i % 2 == 0) -shift else shift, if (i < 2) -shift else shift), scale)
            drawPath(path, if (i < 2) Color.White else FenvorBlue)
            drawPath(path, Color.Black, style = outline)
        }
    }
}

/** Edges of the mark, [height] tall from [topLeft]: the faint watermark on backgrounds and cards. */
fun DrawScope.drawFenvorOutline(topLeft: Offset, height: Float, color: Color, width: Float) {
    val scale = height / MarkHeight
    val stroke = Stroke(width, join = StrokeJoin.Round)
    Pieces.forEach { drawPath(piece(it, topLeft, scale), color, style = stroke) }
}

/** Width of the mark when drawn [height] tall. */
fun fenvorMarkWidth(height: Float) = height * MarkWidth / MarkHeight
