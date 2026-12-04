package fenvor.financa.navigation

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.PreviewSurface
import fenvor.financa.core.designsystem.theme.FenvorTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bottom navigation: four icon-only tabs, each filling an equal slot (the whole slot of the active
 * tab is tinted), and a larger hexagonal + button in the middle that rises above the bar.
 */
@Composable
fun FenvorBottomBar(
    selected: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    val haptic = LocalHapticFeedback.current
    // The bar reaches the screen's bottom edge so the active tint covers the gesture area too;
    // each slot pads its own content above that area.
    val gestureArea = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.bg2)
            .drawBehind { drawLine(colors.border, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
            .height(BarHeight + gestureArea)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopLevelDestination.entries.forEachIndexed { index, destination ->
            if (index == 2) AddButton(onAddClick, Modifier.weight(1f))
            BarItem(
                destination = destination,
                selected = destination == selected,
                onClick = {
                    if (destination != selected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSelect(destination)
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BarItem(
    destination: TopLevelDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    val tile by animateColorAsState(if (selected) colors.accentSoft else Color.Transparent, label = "barTile")
    val icon by animateColorAsState(if (selected) colors.accent2 else colors.faint, label = "barIcon")
    Box(
        modifier
            .fillMaxHeight()
            .background(tile)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        // No visible label, so the icon carries the tab name for TalkBack.
        Icon(painterResource(destination.icon), contentDescription = destination.label, tint = icon, modifier = Modifier.size(31.dp))
    }
}

@Composable
private fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = FenvorTheme.colors
    val haptic = LocalHapticFeedback.current
    val label = "Adicionar"
    Box(modifier.fillMaxHeight().navigationBarsPadding(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .offset(y = -AddButtonRise) // rises above the bar's top edge
                .requiredSize(AddButtonSize) // taller than the bar, so it must not be clamped to the slot
                .shadow(12.dp, HexagonShape, ambientColor = colors.accent2.copy(alpha = 0.4f), spotColor = colors.accent2.copy(alpha = 0.6f))
                .clip(HexagonShape)
                .background(Brush.verticalGradient(listOf(colors.accent, colors.accent2)))
                .clickable(role = Role.Button, onClickLabel = label) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_add),
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(34.dp),
            )
        }
    }
}

/** Pointy-top hexagon with softly rounded corners. */
private object HexagonShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = minOf(size.width, size.height) / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val corners = List(6) { i ->
            val a = Math.toRadians(-90.0 + 60.0 * i)
            Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat())
        }
        val round = 0.18f // fraction of each edge used to round a corner
        val path = Path()
        corners.forEachIndexed { i, corner ->
            val prev = corners[(i + 5) % 6]
            val next = corners[(i + 1) % 6]
            val start = corner + (prev - corner) * round
            val end = corner + (next - corner) * round
            if (i == 0) path.moveTo(start.x, start.y) else path.lineTo(start.x, start.y)
            path.quadraticTo(corner.x, corner.y, end.x, end.y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

private val BarHeight = 64.dp
private val AddButtonSize = 70.dp
private val AddButtonRise = 18.dp

/** How far the + button sticks up above the bar; screens keep their bottom controls clear of it. */
val AddButtonOverhang = (AddButtonSize - BarHeight) / 2 + AddButtonRise

@Preview
@Composable
private fun FenvorBottomBarPreview() = PreviewSurface {
    FenvorBottomBar(TopLevelDestination.WALLET, {}, onAddClick = {})
}
