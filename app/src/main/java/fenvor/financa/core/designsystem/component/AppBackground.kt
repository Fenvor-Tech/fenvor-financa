package fenvor.financa.core.designsystem.component

import fenvor.financa.core.designsystem.theme.FenvorTheme
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * App backdrop: a grid that fades out toward the edges, two blue orbs and a ghost of the brand mark.
 * Still on purpose: it sits behind every screen, and animating it kept the GPU drawing ~60 frames a
 * second even with the app idle.
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier) {
    val colors = FenvorTheme.colors
    Spacer(
        modifier.drawBehind {
            drawRect(colors.bg)
            val cell = 44.dp.toPx()
            var x = -cell / 2
            while (x < size.width) {
                drawLine(colors.grid, Offset(x, 0f), Offset(x, size.height), 1f)
                x += cell
            }
            var y = -cell / 2
            while (y < size.height) {
                drawLine(colors.grid, Offset(0f, y), Offset(size.width, y), 1f)
                y += cell
            }
            // Vignette: the grid fades toward the edges like the web's radial mask.
            drawRect(
                Brush.radialGradient(
                    0.35f to Color.Transparent,
                    1f to colors.bg,
                    center = Offset(size.width / 2, size.height * 0.4f),
                    radius = max(size.width, size.height) * 0.75f,
                ),
            )
            val orbAlpha = if (colors.isDark) 0.08f else 0.11f
            orb(colors.accent.copy(alpha = orbAlpha), Offset(size.width * 0.09f, size.height * 0.06f), size.width * 0.75f)
            orb(colors.accent2.copy(alpha = orbAlpha * 0.85f), Offset(size.width * 0.95f, size.height * 0.935f), size.width * 0.8f)
            // Ghost of the brand mark, large and faint, centered slightly above the middle.
            val ghost = size.width
            drawFenvorOutline(
                Offset((size.width - fenvorMarkWidth(ghost)) / 2, size.height * 0.45f - ghost / 2),
                ghost,
                colors.accent.copy(alpha = 0.07f),
                1.dp.toPx(),
            )
        },
    )
}

private fun DrawScope.orb(color: Color, center: Offset, radius: Float) {
    drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), center = center, radius = radius), radius, center)
}

/** Dashed outline following [shape] (web: `border-dashed`). */
fun Modifier.dashedBorder(color: Color, shape: Shape): Modifier = drawWithContent {
    drawContent()
    val stroke = 1.5.dp.toPx()
    val outline = shape.createOutline(size, layoutDirection, this)
    drawOutline(
        outline,
        color,
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
    )
}
