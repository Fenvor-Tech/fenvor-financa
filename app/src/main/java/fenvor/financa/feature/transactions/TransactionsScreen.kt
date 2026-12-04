package fenvor.financa.feature.transactions

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import fenvor.financa.core.format.Money
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.SheetSection
import fenvor.financa.core.designsystem.component.SheetRow
import fenvor.financa.core.designsystem.component.PickerSheet
import fenvor.financa.R
import fenvor.financa.core.designsystem.component.FenvorCard
import fenvor.financa.core.designsystem.component.AmountText
import fenvor.financa.core.designsystem.component.EmptyState
import fenvor.financa.core.designsystem.component.MonthSelector
import fenvor.financa.core.designsystem.component.PageHeader
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.Segmented
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.format.Dates
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.TransactionType
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth

enum class TransactionFilter(val label: String) { ALL("Todos"), INCOME("Receitas"), EXPENSE("Despesas") }

@Immutable
data class DayGroup(val date: LocalDate, val netCents: Long, val items: List<TransactionItem>)

@Immutable
data class TransactionsUiState(
    val month: YearMonth,
    val filter: TransactionFilter,
    val incomeCents: Long,
    val expenseCents: Long,
    val days: List<DayGroup>,
    /** For each planned fixed item (by id), transactions of the month that may be it, already in. */
    val candidates: Map<Long, List<TransactionItem>> = emptyMap(),
) {
    val balanceCents: Long get() = incomeCents - expenseCents

    companion object {
        /**
         * Transactions of [month] matching [filter], newest day first. From [today]'s month on, the fixed
         * items not seen yet that month show up too, as "Previsto" on their day, and count in the totals.
         */
        fun from(data: FinanceData, month: YearMonth, filter: TransactionFilter, today: LocalDate): TransactionsUiState {
            val pending = if (month < YearMonth.from(today)) {
                emptyList()
            } else {
                data.pendingFixed(month).filter { c -> data.account(c.accountId)?.archived != true && data.card(c.cardId)?.archived != true }
            }
            val planned = pending.map { TransactionItem.planned(data, it, it.dueIn(month)) }
            val (income, expense) = data.totals(month)
            val all = data.inMonth(month).map { TransactionItem.from(data, it) } + planned
            val visible = all.filter {
                when (filter) {
                    TransactionFilter.ALL -> true
                    TransactionFilter.INCOME -> it.type == TransactionType.INCOME
                    TransactionFilter.EXPENSE -> it.type == TransactionType.EXPENSE
                }
            }
            val days = visible.groupBy { it.date }.toSortedMap(reverseOrder()).map { (date, items) ->
                DayGroup(date, items.filter { it.type != TransactionType.TRANSFER }.sumOf { it.signedCents }, items)
            }
            return TransactionsUiState(
                month,
                filter,
                income + planned.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                expense + planned.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
                days,
                pending.associate { c -> c.id to data.fixedCandidates(c, month).map { TransactionItem.from(data, it) } },
            )
        }
    }
}

@Composable
fun TransactionsScreen(
    state: TransactionsUiState,
    onMonthChange: (YearMonth) -> Unit,
    onFilterChange: (TransactionFilter) -> Unit,
    onTransactionClick: (Long) -> Unit,
    onPlannedClick: (TransactionItem) -> Unit,
    onLinkPlanned: (transactionId: Long, fixedId: Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    // A planned item that may already be in: register it now, or pick the transaction that was it.
    var choosing by remember { mutableStateOf<TransactionItem?>(null) }
    choosing?.let { planned ->
        PlannedSheet(
            planned,
            candidates = state.candidates[planned.fixedId].orEmpty(),
            onRegister = { onPlannedClick(planned) },
            onLink = { onLinkPlanned(it, checkNotNull(planned.fixedId)) },
            onDismiss = { choosing = null },
        )
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
    ) {
        item(key = "header") {
            PageHeader("Movimentações", "Lançamentos", description = "Entradas e saídas mês a mês")
            Column(Modifier.padding(horizontal = ScreenMargin)) {
                MonthSelector(state.month, onMonthChange)
                Spacer(Modifier.height(12.dp))
                MonthSummary(state)
                Spacer(Modifier.height(12.dp))
                Segmented(TransactionFilter.entries, state.filter, onFilterChange, label = { it.label })
                Spacer(Modifier.height(8.dp))
            }
        }
        if (state.days.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = "Nenhum lançamento",
                    message = "Nada registrado em ${Dates.monthYearTitle(state.month).lowercase()}. Toque no + para registrar.",
                    modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp),
                )
            }
        }
        items(state.days, key = { it.date.toEpochDay() }, contentType = { "day" }) { day ->
            DayCard(day) { item ->
                when {
                    item.fixedId == null -> onTransactionClick(item.id)
                    state.candidates[item.fixedId].isNullOrEmpty() -> onPlannedClick(item)
                    else -> choosing = item
                }
            }
        }
    }
}

/** "Previsto" tapped while the month has transactions that may be it: register it, or link one of them. */
@Composable
private fun PlannedSheet(
    planned: TransactionItem,
    candidates: List<TransactionItem>,
    onRegister: () -> Unit,
    onLink: (transactionId: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FenvorTheme.colors
    PickerSheet(planned.description, onDismiss) { close ->
        SheetRow(
            text = "Registrar agora · ${Money.format(planned.amountCents)}",
            selected = false,
            onClick = { close(); onRegister() },
            divider = false,
            leading = { IconTile(R.drawable.ic_add, colors.accent2, size = 40.dp) },
        )
        SheetSection("Já caiu? Escolha o lançamento")
        candidates.forEachIndexed { index, c ->
            SheetRow(
                text = "${c.description} · ${Money.format(c.amountCents)} · ${Dates.dayMonth(c.date)}",
                selected = false,
                onClick = { close(); onLink(c.id) },
                divider = index < candidates.lastIndex,
                leading = { IconTile(c.categoryIcon?.drawable() ?: R.drawable.ic_swap_horiz, c.categoryColor?.let(::Color) ?: colors.slate, size = 40.dp) },
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MonthSummary(state: TransactionsUiState) {
    val colors = FenvorTheme.colors
    FenvorCard(Modifier.fillMaxWidth(), cornerMark = false, contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
        Row {
            SummaryCell("Receitas", state.incomeCents, colors.income, Modifier.weight(1f))
            SummaryCell("Despesas", -state.expenseCents, colors.expense, Modifier.weight(1f))
            SummaryCell("Saldo", state.balanceCents, colors.text, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryCell(label: String, cents: Long, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = FenvorTheme.colors.faint)
        Spacer(Modifier.height(4.dp))
        AmountText(cents, style = MaterialTheme.typography.titleSmall, color = color, signed = true)
    }
}

@Composable
private fun DayCard(day: DayGroup, onItemClick: (TransactionItem) -> Unit) {
    val colors = FenvorTheme.colors
    Column(Modifier.padding(horizontal = ScreenMargin, vertical = 6.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                Dates.dayHeader(day.date),
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent3,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            AmountText(day.netCents, style = MaterialTheme.typography.labelSmall, color = colors.faint, signed = true)
        }
        FenvorCard(Modifier.fillMaxWidth(), cornerMark = false, contentPadding = PaddingValues(vertical = 4.dp)) {
            day.items.forEach { item ->
                TransactionRow(item, onClick = { onItemClick(item) })
            }
        }
    }
}
