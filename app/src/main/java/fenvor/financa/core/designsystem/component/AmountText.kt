package fenvor.financa.core.designsystem.component

import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.format.Money
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import kotlin.math.roundToLong

/** Whether amounts are masked (the "eye" toggle). Provided once at the root of the app. */
val LocalHideValues = compositionLocalOf { false }

private const val HIDDEN_AMOUNT = "R$ ••••••"

/**
 * An amount in reais that follows [LocalHideValues] (crossfading when the mask changes).
 * With [countUp] it counts up to the value when it first appears. With [shrinkTo], a value too wide
 * for its space gets a smaller font, down to that size, instead of being cut.
 */
@Composable
fun AmountText(
    cents: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    signed: Boolean = false,
    countUp: Boolean = false,
    shrinkTo: TextUnit = TextUnit.Unspecified,
) {
    val hidden = LocalHideValues.current
    val shown = if (countUp) animatedCents(cents) else cents
    val description = if (hidden) "Valor oculto" else Money.format(cents, signed)
    Crossfade(
        targetState = hidden,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        label = "amountMask",
    ) { masked ->
        val text = if (masked) HIDDEN_AMOUNT else Money.format(shown, signed)
        if (shrinkTo.isSpecified) {
            val resolved = style.merge(color = color.takeOrElse { LocalContentColor.current })
            BasicText(text, style = resolved, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = shrinkTo, maxFontSize = style.fontSize))
        } else {
            Text(text = text, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Animates between successive [target] values (from 0 the first time); always lands exactly on the target. */
@Composable
private fun animatedCents(target: Long): Long {
    val reduced = FenvorTheme.motion.reduced
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    var start by remember { mutableLongStateOf(0L) }
    var end by remember { mutableLongStateOf(target) }
    LaunchedEffect(target) {
        if (target != end) {
            start = lerp(start, end, progress.value)
            end = target
            progress.snapTo(0f)
        }
        if (reduced) progress.snapTo(1f) else progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val p = progress.value
    return if (p >= 1f) end else lerp(start, end, p)
}

private fun lerp(a: Long, b: Long, t: Float): Long = a + ((b - a) * t.toDouble()).roundToLong()

@Preview
@Composable
private fun AmountTextPreview() = PreviewSurface {
    AmountText(421837, style = MaterialTheme.typography.displayMedium)
    AmountText(-18820, signed = true, color = FenvorTheme.colors.expense)
}
