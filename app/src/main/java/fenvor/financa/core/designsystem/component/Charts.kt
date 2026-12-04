package fenvor.financa.core.designsystem.component

import fenvor.financa.core.designsystem.theme.FenvorTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.hypot

/** Progress that animates from 0 to 1 once, on first display. Read it in the draw phase. */
@Composable
private fun rememberEntryProgress(durationMillis: Int = 800): Animatable<Float, *> {
    val reduced = FenvorTheme.motion.reduced
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis, easing = FastOutSlowInEasing))
    }
    return progress
}

/** Rounded accent bar that grows in (web: `barGrow`); turns red from [warnAt]. */
@Composable
fun ProgressBar(
    fraction: Float,
    contentDescription: String,
    modifier: Modifier = Modifier,
    warnAt: Float = 0.85f,
    color: Color? = null,
    track: Color? = null,
) {
    val colors = FenvorTheme.colors
    val clamped = fraction.coerceIn(0f, 1f)
    val entry = rememberEntryProgress()
    val animated by animateFloatAsState(clamped, label = "progress")
    val fill = when {
        color != null -> Brush.horizontalGradient(listOf(color, color))
        clamped >= warnAt -> Brush.horizontalGradient(listOf(colors.danger, colors.danger))
        else -> Brush.horizontalGradient(listOf(colors.accent, colors.accent2))
    }
    val trackColor = track ?: colors.border
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
            },
    ) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(trackColor, cornerRadius = radius)
        val width = size.width * animated * entry.value
        if (width > 0f) drawRoundRect(fill, size = Size(width.coerceAtLeast(size.height), size.height), cornerRadius = radius)
    }
}

@Immutable
data class DonutSlice(val value: Long, val color: Color)

/**
 * Donut chart with rounded arcs that sweep in on first display. Tapping a slice selects it
 * (again to clear); the others fade. [center] draws inside the hole.
 */
@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    selectedIndex: Int?,
    onSelect: (Int?) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    thickness: Dp = 16.dp,
    center: @Composable BoxScope.() -> Unit = {},
) {
    val entry = rememberEntryProgress(1000)
    val total = slices.sumOf { it.value }.toFloat()
    val track = FenvorTheme.colors.border
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .size(size)
                .semantics { this.contentDescription = contentDescription }
                .pointerInput(slices, selectedIndex) {
                    detectTapGestures { tap ->
                        if (total <= 0f) return@detectTapGestures
                        val c = Offset(this.size.width / 2f, this.size.height / 2f)
                        val distance = hypot(tap.x - c.x, tap.y - c.y)
                        val outer = this.size.width / 2f
                        if (distance < outer - thickness.toPx() * 2.5f || distance > outer) return@detectTapGestures
                        // Angle measured clockwise from 12 o'clock, 0..360.
                        val angle = (Math.toDegrees(atan2((tap.y - c.y).toDouble(), (tap.x - c.x).toDouble())) + 450.0) % 360.0
                        var acc = 0.0
                        val hit = slices.indexOfFirst { slice ->
                            acc += slice.value / total * 360.0
                            angle < acc
                        }
                        onSelect(if (hit == selectedIndex) null else hit)
                    }
                },
        ) {
            val stroke = thickness.toPx()
            val inset = stroke * 0.75f
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            if (total <= 0f) return@Canvas
            val sweepTotal = 360f * entry.value
            // Round caps eat into the neighbours, so leave a gap a bit wider than the stroke.
            val gapDegrees = if (slices.size > 1) Math.toDegrees((stroke * 1.1f / (arcSize.width / 2)).toDouble()).toFloat() else 0f
            var start = -90f
            slices.forEachIndexed { i, slice ->
                val sweep = slice.value / total * sweepTotal
                val visible = sweep - gapDegrees
                if (visible > 0.5f) {
                    val dimmed = selectedIndex != null && selectedIndex != i
                    drawArc(
                        color = if (dimmed) slice.color.copy(alpha = 0.25f) else slice.color,
                        startAngle = start + gapDegrees / 2,
                        sweepAngle = visible,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(if (i == selectedIndex) stroke * 1.3f else stroke, cap = StrokeCap.Round),
                    )
                }
                start += sweep
            }
        }
        center()
    }
}

@Immutable
data class MonthBars(val label: String, val incomeCents: Long, val expenseCents: Long)

/** Income vs expense bars per month, growing in on first display. */
@Composable
fun MonthlyBarChart(
    months: List<MonthBars>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
) {
    val colors = FenvorTheme.colors
    val entry = rememberEntryProgress()
    val max = months.maxOfOrNull { maxOf(it.incomeCents, it.expenseCents) }?.coerceAtLeast(1L) ?: 1L
    Column(modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .semantics { this.contentDescription = contentDescription },
        ) {
            for (step in 0..3) {
                val y = size.height * step / 3f
                drawLine(colors.border, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            if (months.isEmpty()) return@Canvas
            val slot = size.width / months.size
            val barWidth = minOf(slot * 0.24f, 14.dp.toPx())
            val corner = CornerRadius(barWidth / 2)
            months.forEachIndexed { i, m ->
                val x = slot * i + slot / 2
                val incomeHeight = size.height * (m.incomeCents.toFloat() / max) * entry.value
                val expenseHeight = size.height * (m.expenseCents.toFloat() / max) * entry.value
                if (incomeHeight > 0f) {
                    drawRoundRect(colors.income, Offset(x - barWidth - 2.dp.toPx(), size.height - incomeHeight), Size(barWidth, incomeHeight), corner)
                }
                if (expenseHeight > 0f) {
                    drawRoundRect(colors.expense, Offset(x + 2.dp.toPx(), size.height - expenseHeight), Size(barWidth, expenseHeight), corner)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            months.forEach { m ->
                Text(
                    m.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.faint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Preview
@Composable
private fun ChartsPreview() = PreviewSurface {
    ProgressBar(0.62f, "Limite usado")
    DonutChart(
        slices = listOf(DonutSlice(50, Color(0xFF008CFF)), DonutSlice(30, Color(0xFF3B9EE8)), DonutSlice(20, Color(0xFF8F7BF0))),
        selectedIndex = null,
        onSelect = {},
        contentDescription = "",
    )
    MonthlyBarChart(listOf(MonthBars("JUL", 600000, 420000), MonthBars("AGO", 610000, 510000)), "")
}
