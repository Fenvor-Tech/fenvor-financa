package fenvor.financa.core.designsystem.component

import fenvor.financa.R
import fenvor.financa.core.designsystem.theme.FenvorTheme
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * Accent gradient button with the moving shimmer of the web's primary button.
 * Disabled: flat grey, no shimmer.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes icon: Int? = null,
) {
    val colors = FenvorTheme.colors
    val shape = MaterialTheme.shapes.small
    // Read only in the draw phase. `reduced` is fixed for the whole composition.
    val shimmer: State<Float> = if (FenvorTheme.motion.reduced || !enabled) {
        remember { mutableFloatStateOf(-1f) }
    } else {
        rememberInfiniteTransition(label = "shimmer").animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing)),
            label = "shimmerX",
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .then(
                if (enabled) {
                    Modifier.shadow(10.dp, shape, ambientColor = colors.accent2.copy(alpha = 0.4f), spotColor = colors.accent2.copy(alpha = 0.55f))
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(
                if (enabled) Brush.verticalGradient(listOf(colors.accent, colors.accent2)) else Brush.verticalGradient(listOf(colors.border, colors.border)),
            )
            .drawWithContent {
                drawContent()
                val x = shimmer.value
                if (x < -0.5f) return@drawWithContent
                val center = size.width * x
                val band = size.width * 0.35f
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
                        start = Offset(center - band, 0f),
                        end = Offset(center + band, size.height),
                    ),
                )
            }
            .clickable(enabled = enabled, role = Role.Button, indication = ripple(color = Color.White), interactionSource = null, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val content = if (enabled) Color.White else colors.faint
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

/** White bordered button (web: `Button` default variant). */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    val colors = FenvorTheme.colors
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = modifier
            .height(42.dp)
            .alpha(if (enabled) 1f else 0.6f)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.border, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.accent2, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = colors.slate)
    }
}

/** Full-width accent outlined button: the call to action inside a card ("Adicionar conta"). */
@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) {
    val colors = FenvorTheme.colors
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(shape)
            .border(1.5.dp, colors.accent2, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.accent2, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = colors.accent3)
    }
}

@Preview
@Composable
private fun ButtonsPreview() = PreviewSurface {
    PrimaryButton("Salvar", {}, icon = R.drawable.ic_check)
    Spacer(Modifier.height(12.dp))
    PrimaryButton("Salvar", {}, enabled = false)
    Spacer(Modifier.height(12.dp))
    SecondaryButton("Nova conta", {}, icon = R.drawable.ic_add)
    Spacer(Modifier.height(12.dp))
    OutlineButton("Adicionar conta", {})
}
