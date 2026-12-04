package fenvor.financa.navigation

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.TopBar
import fenvor.financa.core.designsystem.theme.FenvorTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The tabs of the "Adicionar" screen that the + button opens, in order. */
enum class AddTab(val label: String, val title: String) {
    TRANSACTION("Lançamento", "Novo lançamento"),
    ACCOUNT("Conta", "Nova conta"),
    CARD("Cartão", "Novo cartão"),
}

/**
 * Close button, title and tabs stay put while the form of the selected tab slides in from the side
 * of travel. [form] draws one tab's form without its own top bar.
 */
@Composable
fun AddScreen(
    tab: AddTab,
    onTabChange: (AddTab) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    form: @Composable (AddTab) -> Unit,
) {
    Column(modifier.fillMaxSize().background(FenvorTheme.colors.bg)) {
        TopBar(tab.title, navigationIcon = R.drawable.ic_close, navigationLabel = "Fechar", onNavigationClick = onClose)
        AddTabs(tab, onTabChange, Modifier.padding(bottom = 12.dp))
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(260)) { w -> if (forward) w / 3 else -w / 3 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(260)) { w -> if (forward) -w / 3 else w / 3 } + fadeOut(tween(160)))
            },
            modifier = Modifier.weight(1f).clipToBounds(),
            label = "addTab",
        ) { shown ->
            Box(Modifier.fillMaxSize()) { form(shown) }
        }
    }
}

/** The active tab is tinted orange like the bottom bar's, with the underline; both slide along. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTabs(selected: AddTab, onSelect: (AddTab) -> Unit, modifier: Modifier = Modifier) {
    val colors = FenvorTheme.colors
    PrimaryTabRow(
        selectedTabIndex = selected.ordinal,
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = colors.accent3,
        indicator = {
            Box(
                Modifier
                    .tabIndicatorOffset(selected.ordinal, matchContentSize = false)
                    .fillMaxSize()
                    .background(colors.accentSoft),
            )
            TabRowDefaults.PrimaryIndicator(
                Modifier.tabIndicatorOffset(selected.ordinal, matchContentSize = true),
                width = Dp.Unspecified,
                color = colors.accent,
            )
        },
        divider = { HorizontalDivider(color = colors.border) },
    ) {
        AddTab.entries.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                text = { Text(tab.label, style = MaterialTheme.typography.titleSmall) },
                selectedContentColor = colors.accent3,
                unselectedContentColor = colors.faint,
            )
        }
    }
}
