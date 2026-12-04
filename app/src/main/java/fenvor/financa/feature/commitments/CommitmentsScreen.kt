package fenvor.financa.feature.commitments

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.ConfirmDialog
import fenvor.financa.core.designsystem.component.AmountText
import fenvor.financa.core.designsystem.component.Badge
import fenvor.financa.core.designsystem.component.BadgeTone
import fenvor.financa.core.designsystem.component.EmptyState
import fenvor.financa.core.designsystem.component.FenvorCard
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.PrimaryButton
import fenvor.financa.core.designsystem.component.ProgressBar
import fenvor.financa.core.designsystem.component.ScreenMargin
import fenvor.financa.core.designsystem.component.Segmented
import fenvor.financa.core.designsystem.component.TopBar
import fenvor.financa.core.designsystem.component.color
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.format.Dates
import fenvor.financa.core.format.Money
import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionType
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth

/** A fixed monthly income or expense, and whether this month's already happened. */
@Immutable
data class FixedItem(val commitment: Commitment, val sourceName: String, val doneThisMonth: Boolean, val categoryColor: Long?)

/** An installment plan and how far along it is. */
@Immutable
data class PlanItem(
    val commitment: Commitment,
    val sourceName: String,
    val total: Int,
    /** Paid before registering, plus the saved ones already settled. */
    val paid: Int,
    val anticipated: Int,
    val remainingCents: Long,
    /** The installments still to pay, earliest first. */
    val remaining: List<Transaction>,
    val categoryColor: Long?,
)

@Immutable
data class CommitmentsUiState(val fixed: List<FixedItem>, val plans: List<PlanItem>) {
    companion object {
        fun from(data: FinanceData, today: LocalDate): CommitmentsUiState {
            val pending = data.pendingFixed(YearMonth.from(today)).map { it.id }.toSet()
            fun sourceOf(c: Commitment) = data.account(c.accountId)?.name ?: data.card(c.cardId)?.nickname ?: "—"
            val (fixed, plans) = data.commitments.partition { it.kind == CommitmentKind.FIXED }
            return CommitmentsUiState(
                fixed = fixed.map { FixedItem(it, sourceOf(it), it.id !in pending, data.category(it.categoryId)?.color) },
                plans = plans.map { c ->
                    val remaining = data.installmentsOf(c).filter { !data.isSettled(it, today) }.sortedBy { it.date }
                    val total = checkNotNull(c.totalInstallments)
                    PlanItem(
                        commitment = c,
                        sourceName = sourceOf(c),
                        total = total,
                        paid = (total - c.anticipated - remaining.size).coerceAtLeast(0),
                        anticipated = c.anticipated,
                        remainingCents = remaining.sumOf { it.amountCents },
                        remaining = remaining,
                        categoryColor = data.category(c.categoryId)?.color,
                    )
                },
            )
        }
    }
}

/**
 * Installment [t] paid off now: from an account it is paid today; on a card it moves to the invoice
 * open today, as banks do when an installment is anticipated.
 */
fun FinanceData.anticipate(t: Transaction, today: LocalDate): Transaction {
    val card = card(t.cardId) ?: return t.copy(paid = true, date = today)
    return t.copy(date = today, invoiceMonth = card.invoiceMonthFor(today))
}

private enum class CommitmentTab(val label: String) { FIXED("Todo mês"), PLANS("Parcelados") }

/**
 * Fixed incomes and expenses (with this month's status) and installment plans (with their progress).
 * A fixed one can be ended; a plan can have its next installment anticipated or be deleted.
 */
@Composable
fun CommitmentsScreen(
    state: CommitmentsUiState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onAnticipate: (Transaction) -> Unit,
    onDelete: (commitmentId: Long, unpaidIds: List<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    var tab by rememberSaveable { mutableStateOf(CommitmentTab.FIXED) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    Column(modifier.fillMaxSize().background(colors.bg).navigationBarsPadding()) {
        TopBar("Fixos e parcelas", navigationIcon = R.drawable.ic_arrow_back, navigationLabel = "Voltar", onNavigationClick = onBack)
        Segmented(
            options = CommitmentTab.entries,
            selected = tab,
            onSelect = { tab = it },
            label = { it.label },
            modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 8.dp),
        )
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenMargin, vertical = 8.dp)) {
            val empty = if (tab == CommitmentTab.FIXED) state.fixed.isEmpty() else state.plans.isEmpty()
            if (empty) {
                item(key = "empty-$tab") {
                    EmptyState(
                        title = if (tab == CommitmentTab.FIXED) "Nada fixo ainda" else "Nenhum parcelamento",
                        message = if (tab == CommitmentTab.FIXED) {
                            "Cadastre salário e serviços pagos todo mês: ligue \"Fixo ou parcelado\" (ou \"Receita fixa\") ao criar o lançamento."
                        } else {
                            "Cadastre compras parceladas, financiamentos e consórcios: ligue \"Fixo ou parcelado\" e escolha \"Parcelado\"."
                        },
                        icon = R.drawable.ic_calendar_today,
                    )
                }
            } else {
                item(key = "list-$tab") {
                    FenvorCard(Modifier.fillMaxWidth(), cornerMark = false, contentPadding = PaddingValues(vertical = 4.dp)) {
                        if (tab == CommitmentTab.FIXED) {
                            state.fixed.forEachIndexed { index, item ->
                                if (index > 0) HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                                FixedRow(item) { openId = item.commitment.id }
                            }
                        } else {
                            state.plans.forEachIndexed { index, item ->
                                if (index > 0) HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = 16.dp))
                                PlanRow(item) { openId = item.commitment.id }
                            }
                        }
                    }
                }
            }
        }
        PrimaryButton(
            text = "Novo lançamento",
            onClick = onAdd,
            icon = R.drawable.ic_add,
            modifier = Modifier.padding(horizontal = ScreenMargin, vertical = 12.dp),
        )
    }
    state.fixed.firstOrNull { it.commitment.id == openId }?.let { item ->
        ConfirmDialog(
            title = item.commitment.description,
            text = "Palavra na notificação: \"${item.commitment.keyword}\".\n\n" +
                "Encerrar faz o app parar de esperar por ele todo mês. Os lançamentos já feitos continuam.",
            confirmLabel = "Encerrar",
            onConfirm = { onDelete(item.commitment.id, emptyList()) },
            onDismiss = { openId = null },
            dismissLabel = "Fechar",
        )
    }
    state.plans.firstOrNull { it.commitment.id == openId }?.let { item ->
        val next = item.remaining.firstOrNull()
        ConfirmDialog(
            title = item.commitment.description,
            text = "Palavra na notificação: \"${item.commitment.keyword}\".\n\n" +
                "Antecipar dá baixa na próxima parcela hoje (no cartão, ela vai para a fatura aberta).",
            confirmLabel = "Excluir",
            onConfirm = { deletingId = item.commitment.id },
            onDismiss = { openId = null },
            dismissLabel = "Fechar",
            extra = if (next != null) "Antecipar próxima" to { onAnticipate(next) } else null,
        )
    }
    state.plans.firstOrNull { it.commitment.id == deletingId }?.let { item ->
        ConfirmDialog(
            title = "Excluir ${item.commitment.description}?",
            text = "As ${item.remaining.size} parcelas que faltam serão apagadas. As já pagas continuam. Não dá para desfazer.",
            confirmLabel = "Excluir",
            onConfirm = { onDelete(item.commitment.id, item.remaining.map { it.id }) },
            onDismiss = { deletingId = null },
        )
    }
}

@Composable
private fun FixedRow(item: FixedItem, onClick: () -> Unit) {
    val c = item.commitment
    val colors = FenvorTheme.colors
    val income = c.type == TransactionType.INCOME
    RowFrame(onClick, icon = if (income) R.drawable.ic_trending_up else R.drawable.ic_receipt_long, tint = item.categoryColor) {
        Column(Modifier.weight(1f)) {
            Text(c.description, style = MaterialTheme.typography.titleSmall, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Todo dia ${c.dayOfMonth} · ${item.sourceName}", style = MaterialTheme.typography.bodySmall, color = colors.faint, maxLines = 1)
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            AmountText(if (income) c.amountCents else -c.amountCents, style = MaterialTheme.typography.titleSmall, color = c.type.color(), signed = true)
            Spacer(Modifier.height(4.dp))
            when {
                item.doneThisMonth && income -> Badge("Recebido", BadgeTone.Success)
                item.doneThisMonth -> Badge("Pago", BadgeTone.Success)
                else -> Badge("Pendente", BadgeTone.Warn)
            }
        }
    }
}

@Composable
private fun PlanRow(item: PlanItem, onClick: () -> Unit) {
    val c = item.commitment
    val colors = FenvorTheme.colors
    val next = item.remaining.firstOrNull()
    RowFrame(onClick, icon = R.drawable.ic_credit_card, tint = item.categoryColor) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    c.description,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                AmountText(c.amountCents, style = MaterialTheme.typography.titleSmall, color = colors.text)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(c.kind.label(), BadgeTone.Neutral)
                Spacer(Modifier.width(6.dp))
                Text(item.sourceName, style = MaterialTheme.typography.bodySmall, color = colors.faint, maxLines = 1)
            }
            ProgressBar(
                fraction = (item.paid + item.anticipated).toFloat() / item.total,
                contentDescription = "${item.paid + item.anticipated} de ${item.total} parcelas quitadas",
                warnAt = 2f,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            Text(
                listOfNotNull(
                    "${item.paid}/${item.total} pagas",
                    "${item.anticipated} adiantadas".takeIf { item.anticipated > 0 },
                    if (next != null) "faltam ${item.remaining.size} (${Money.format(item.remainingCents)})" else "quitado",
                    next?.let { "próxima ${Dates.dayMonth(it.date)}" },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.dim,
            )
        }
    }
}

@Composable
private fun RowFrame(onClick: () -> Unit, icon: Int, tint: Long?, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Ver opções", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint?.let(::Color) ?: FenvorTheme.colors.slate, size = 38.dp)
        Spacer(Modifier.width(14.dp))
        content()
    }
}
