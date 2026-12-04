package fenvor.financa.core.designsystem.component

import fenvor.financa.R
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.format.Dates
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.YearMonth

/** Horizontal margin of every screen. */
val ScreenMargin = 20.dp

/** Mono accent caption with a fading line before it (web: `Kicker`). */
@Composable
fun Kicker(text: String, modifier: Modifier = Modifier) {
    val colors = FenvorTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 22.dp, height = 1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, colors.border2))),
        )
        Spacer(Modifier.width(9.dp))
        Text(text.uppercase(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp), color = colors.accent3)
    }
}

/** Kicker + accent pill + title + description (web: `PageHeader`). Handles the status bar. */
@Composable
fun PageHeader(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    actions: @Composable () -> Unit = {},
) {
    val colors = FenvorTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = ScreenMargin, end = 12.dp, top = 20.dp, bottom = 16.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            Kicker(kicker, Modifier.padding(bottom = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(width = 6.dp, height = 26.dp)
                        .border(3.dp, colors.accent, CircleShape),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.text,
                    modifier = Modifier.semantics { heading() },
                )
            }
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodyMedium, color = colors.dim, modifier = Modifier.padding(top = 6.dp))
            }
        }
        actions()
    }
}

/** Back/close button + title, for secondary screens and forms. Handles the status bar. */
@Composable
fun TopBar(
    title: String,
    @DrawableRes navigationIcon: Int,
    navigationLabel: String,
    onNavigationClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(60.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onNavigationClick) {
            Icon(painterResource(navigationIcon), contentDescription = navigationLabel, tint = FenvorTheme.colors.slate)
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = FenvorTheme.colors.text,
            modifier = Modifier
                .padding(start = 4.dp)
                .semantics { heading() },
        )
    }
}

/** Accent icon + title + fading line + optional count and action (web: `SectionTitle`). */
@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    count: Int? = null,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = FenvorTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = ScreenMargin, end = if (actionLabel != null) 8.dp else ScreenMargin, top = 18.dp, bottom = 8.dp)
            .height(36.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.accent2, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text, modifier = Modifier.semantics { heading() })
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            CountPill(count)
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(colors.border, Color.Transparent))),
        )
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = colors.accent2)
            }
        }
    }
}

/** Small mono counter pill (web: `CountPill`). */
@Composable
fun CountPill(count: Int) {
    val colors = FenvorTheme.colors
    Text(
        count.toString(),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
        color = colors.faint,
        modifier = Modifier
            .border(1.dp, colors.border, CircleShape)
            .background(colors.surface, CircleShape)
            .padding(horizontal = 8.dp, vertical = 1.dp),
    )
}

enum class BadgeTone { Success, Warn, Neutral, Danger }

/** Pill with a colored dot (web: `Badge`). */
@Composable
fun Badge(text: String, tone: BadgeTone, modifier: Modifier = Modifier) {
    val colors = FenvorTheme.colors
    val (fg, bg, dot) = when (tone) {
        BadgeTone.Success -> Triple(colors.success, colors.successSoft, colors.success)
        BadgeTone.Warn -> Triple(colors.accent3, colors.accentSoft, colors.accent2)
        BadgeTone.Neutral -> Triple(colors.faint, colors.bg, colors.faint2)
        BadgeTone.Danger -> Triple(colors.danger, colors.dangerSoft, colors.danger)
    }
    Row(
        modifier
            .background(bg, CircleShape)
            .border(1.dp, dot.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(6.dp).background(dot, CircleShape))
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize), color = fg)
    }
}

/** "‹ Dezembro 2026 ›" — the label slides in the direction of travel. */
@Composable
fun MonthSelector(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.surface, MaterialTheme.shapes.small)
            .border(1.dp, colors.border, MaterialTheme.shapes.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
            Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = "Mês anterior", tint = colors.slate)
        }
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally { if (forward) it / 4 else -it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (forward) -it / 4 else it / 4 } + fadeOut())
            },
            modifier = Modifier.weight(1f),
            label = "month",
        ) { shown ->
            Text(
                Dates.monthYearTitle(shown),
                style = MaterialTheme.typography.titleSmall,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        IconButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = "Próximo mês", tint = colors.slate)
        }
    }
}

/**
 * Placeholder for an empty list (web: "Nada por aqui ainda" box). Dashed outline on its own;
 * [bordered] = false inside a card that already frames it.
 */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = R.drawable.ic_inbox,
    bordered: Boolean = true,
    action: @Composable () -> Unit = {},
) {
    val colors = FenvorTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .then(if (bordered) Modifier.dashedBorder(colors.border2, MaterialTheme.shapes.large) else Modifier)
            .padding(horizontal = if (bordered) 24.dp else 0.dp, vertical = if (bordered) 28.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconTile(icon, tint = colors.faint2, background = colors.bg, size = 52.dp)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = colors.slate)
        Spacer(Modifier.height(4.dp))
        Text(message, style = MaterialTheme.typography.bodySmall, color = colors.faint, textAlign = TextAlign.Center)
        action()
    }
}

@Preview
@Composable
private fun HeadersPreview() = PreviewSurface {
    PageHeader("Visão geral", "Início", description = "Seu dinheiro em um só lugar")
    SectionTitle("Contas", icon = R.drawable.ic_account_balance_wallet, count = 3, actionLabel = "Gerenciar")
    Badge("Pendente", BadgeTone.Warn)
    MonthSelector(YearMonth.of(2026, 12), {})
    EmptyState("Nada por aqui ainda", "Seus lançamentos aparecem aqui.")
}
