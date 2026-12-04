package fenvor.financa.core.designsystem.component

import fenvor.financa.R
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.designsystem.theme.TileShape
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The standard card (web: `Card`): white with a faint vertical gradient, thin border, soft shadow and
 * the Fenvor accent corner mark at the top start. Clickable when [onClick] is given.
 */
@Composable
fun FenvorCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    cornerMark: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FenvorTheme.colors
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = modifier
            .shadow(elevation = 8.dp, shape = shape, ambientColor = colors.shadow.copy(alpha = 0.12f), spotColor = colors.shadow.copy(alpha = 0.22f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.surface, colors.surfaceEnd)))
            .border(1.dp, colors.border, shape)
            .then(if (cornerMark) Modifier.cornerMark(colors.accent) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/** Small accent "L" at the top-start corner (web: `.chamfer::before`, 13px inset, 6px arms). */
private fun Modifier.cornerMark(color: Color): Modifier = drawWithContent {
    drawContent()
    val inset = 13.dp.toPx()
    val arm = 6.dp.toPx()
    val stroke = 2.dp.toPx()
    val start = inset + stroke / 2
    drawLine(color, Offset(start, start), Offset(start + arm, start), stroke, StrokeCap.Square)
    drawLine(color, Offset(start, start), Offset(start, start + arm), stroke, StrokeCap.Square)
}

/** Card heading: accent icon tile, title, optional subtitle and trailing action (web: `CardHeader`). */
@Composable
fun CardHeader(
    @DrawableRes icon: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, tint = FenvorTheme.colors.accent2, background = FenvorTheme.colors.accentSoft)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = FenvorTheme.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = FenvorTheme.colors.faint)
            }
        }
        action()
    }
}

/** Rounded-square icon holder; categories and accounts tint it with their own color. */
@Composable
fun IconTile(
    @DrawableRes icon: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    background: Color = tint.copy(alpha = 0.13f),
    size: Dp = 38.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(MaterialTheme.shapes.small)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Grey sub-block inside cards (web: `Tile`). */
@Composable
fun Tile(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FenvorTheme.colors
    Column(
        modifier = modifier
            .clip(TileShape)
            .background(colors.surface2)
            .border(1.dp, colors.border, TileShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

@Preview
@Composable
private fun CardPreview() = PreviewSurface {
    FenvorCard(Modifier.fillMaxWidth()) {
        CardHeader(R.drawable.ic_account_balance_wallet, "Contas", subtitle = "Saldo de cada conta")
        Tile(Modifier.fillMaxWidth()) { Text("Tile") }
    }
}
