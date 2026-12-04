package fenvor.financa.feature.reports

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.FenvorCard
import fenvor.financa.core.designsystem.component.AmountText
import fenvor.financa.core.designsystem.component.CardHeader
import fenvor.financa.core.designsystem.component.DonutChart
import fenvor.financa.core.designsystem.component.DonutSlice
import fenvor.financa.core.designsystem.component.EmptyState
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.MonthBars
import fenvor.financa.core.designsystem.component.MonthSelector
import fenvor.financa.core.designsystem.component.MonthlyBarChart
import fenvor.financa.core.designsystem.component.PageHeader
import fenvor.financa.core.designsystem.component.ProgressBar
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.format.Dates
import fenvor.financa.core.model.Category
import fenvor.financa.core.model.CategoryIcon
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.TransactionType
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.YearMonth

@Immutable
data class CategorySpending(val category: Category, val cents: Long, val fraction: Float) {
    companion object {
        /** Stands for the expenses with no category, so they still count in the chart and the total. */
        val Uncategorized = Category(0, "Sem categoria", CategoryIcon.OTHER, 0xFF8A94A6, TransactionType.EXPENSE)

        /** Expenses of [month] per category (the uncategorized ones together), biggest first. */
        fun of(data: FinanceData, month: YearMonth): List<CategorySpending> {
            val expenses = data.inMonth(month).filter { it.type == TransactionType.EXPENSE }
            val total = expenses.sumOf { it.amountCents }
            if (total == 0L) return emptyList()
            return expenses.groupBy { it.categoryId }
                .map { (id, list) ->
                    val category = data.category(id) ?: Uncategorized
                    val cents = list.sumOf { it.amountCents }
                    CategorySpending(category, cents, cents.toFloat() / total)
                }
                .sortedByDescending { it.cents }
        }
    }
}

@Immutable
data class ReportsUiState(
    val month: YearMonth,
    val totalExpenseCents: Long,
    val spending: List<CategorySpending>,
    /** The selected month and the 5 before it, oldest first. */
    val months: List<MonthBars>,
) {
    val hasHistory: Boolean get() = months.any { it.incomeCents > 0 || it.expenseCents > 0 }

    companion object {
        fun from(data: FinanceData, month: YearMonth): ReportsUiState {
            val bars = (5 downTo 0).map { back ->
                val m = month.minusMonths(back.toLong())
                val (income, expense) = data.totals(m)
                MonthBars(Dates.monthShort(m), income, expense)
            }
            val spending = CategorySpending.of(data, month)
            return ReportsUiState(month, spending.sumOf { it.cents }, spending, bars)
        }
    }
}

@Composable
fun ReportsScreen(
    state: ReportsUiState,
    onMonthChange: (YearMonth) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    // Which category is highlighted: UI element state, shared by the donut and the list.
    var selected by rememberSaveable(state.month) { mutableStateOf<Int?>(null) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
    ) {
        item(key = "header") {
            PageHeader("Análise", "Relatórios", description = "Para onde o seu dinheiro vai")
            MonthSelector(state.month, onMonthChange, Modifier.padding(horizontal = ScreenMargin))
            Spacer(Modifier.height(14.dp))
        }
        item(key = "spending") {
            FenvorCard(Modifier.fillMaxWidth().padding(horizontal = ScreenMargin)) {
                CardHeader(R.drawable.ic_category, "Despesas por categoria", subtitle = Dates.monthYearTitle(state.month))
                if (state.spending.isEmpty()) {
                    EmptyState("Sem despesas", "Nenhuma despesa registrada neste mês.", icon = R.drawable.ic_bar_chart)
                } else {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        DonutChart(
                            slices = state.spending.map { DonutSlice(it.cents, Color(it.category.color)) },
                            selectedIndex = selected,
                            onSelect = { selected = it },
                            contentDescription = "Gráfico de despesas por categoria",
                            size = 200.dp,
                            thickness = 18.dp,
                        ) {
                            val focus = selected?.let(state.spending::getOrNull)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    (focus?.category?.name ?: "Total").uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.faint,
                                    textAlign = TextAlign.Center,
                                )
                                AmountText(focus?.cents ?: state.totalExpenseCents, style = MaterialTheme.typography.titleMedium, color = colors.text)
                                if (focus != null) {
                                    Text("${(focus.fraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = Color(focus.category.color))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    state.spending.forEachIndexed { index, item ->
                        CategoryBreakdownRow(
                            item = item,
                            selected = selected == index,
                            onClick = { selected = if (selected == index) null else index },
                        )
                    }
                }
            }
        }
        item(key = "evolution") {
            FenvorCard(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenMargin)
                    .padding(top = 14.dp),
            ) {
                CardHeader(R.drawable.ic_bar_chart, "Evolução", subtitle = "Receitas e despesas dos últimos 6 meses")
                if (!state.hasHistory) {
                    EmptyState("Sem histórico ainda", "O gráfico aparece conforme você registra lançamentos.", icon = R.drawable.ic_trending_up)
                } else {
                    MonthlyBarChart(state.months, contentDescription = "Receitas e despesas dos últimos 6 meses")
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Legend("Receitas", colors.income)
                        Legend("Despesas", colors.expense)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownRow(item: CategorySpending, selected: Boolean, onClick: () -> Unit) {
    val colors = FenvorTheme.colors
    val tint = Color(item.category.color)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(if (selected) colors.accentSoft else Color.Transparent)
            .selectable(selected = selected, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(item.category.icon.drawable(), tint, size = 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                AmountText(item.cents, style = MaterialTheme.typography.titleSmall, color = colors.text)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressBar(item.fraction, contentDescription = "${item.category.name}: ${(item.fraction * 100).toInt()}%", color = tint, modifier = Modifier.weight(1f))
                Text(
                    "${(item.fraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.faint,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(44.dp),
                )
            }
        }
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = FenvorTheme.colors.faint)
    }
}
