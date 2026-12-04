package fenvor.financa.feature.transactions

import fenvor.financa.R
import fenvor.financa.core.designsystem.component.AmountText
import fenvor.financa.core.designsystem.component.Badge
import fenvor.financa.core.designsystem.component.BadgeTone
import fenvor.financa.core.designsystem.component.IconTile
import fenvor.financa.core.designsystem.component.color
import fenvor.financa.core.designsystem.component.drawable
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.designsystem.theme.FenvorTheme
import fenvor.financa.core.model.CategoryIcon
import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionSource
import fenvor.financa.core.model.TransactionType
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** A transaction ready to show in a list (names resolved, installment label built). */
@Immutable
data class TransactionItem(
    val id: Long,
    val description: String,
    val amountCents: Long,
    val type: TransactionType,
    val date: LocalDate,
    val categoryName: String?,
    val categoryIcon: CategoryIcon?,
    val categoryColor: Long?,
    /** "Nubank", or "Nubank → Reserva" for transfers. */
    val sourceName: String,
    val paid: Boolean,
    val installmentLabel: String?,
    val fromNotification: Boolean,
    /** Compra, Financiamento or Consórcio, for an installment of a plan. */
    val tag: String? = null,
    /** "Pix", "Débito"…, when the notification said. */
    val methodLabel: String? = null,
    /** Set on a fixed item expected on [date] that hasn't happened yet: a "Previsto" row with no transaction (id 0). */
    val fixedId: Long? = null,
) {
    /** Negative for expenses, so lists can show the sign. */
    val signedCents: Long get() = if (type == TransactionType.EXPENSE) -amountCents else amountCents

    companion object {
        /** Fixed item [c]'s occurrence expected on [date], not registered yet. */
        fun planned(data: FinanceData, c: Commitment, date: LocalDate): TransactionItem {
            val category = data.category(c.categoryId)
            return TransactionItem(
                id = 0,
                description = c.description,
                amountCents = c.amountCents,
                type = c.type,
                date = date,
                categoryName = category?.name,
                categoryIcon = category?.icon,
                categoryColor = category?.color,
                sourceName = data.account(c.accountId)?.name ?: data.card(c.cardId)?.nickname ?: "—",
                paid = false,
                installmentLabel = null,
                fromNotification = false,
                tag = "Todo mês",
                fixedId = c.id,
            )
        }

        fun from(data: FinanceData, t: Transaction): TransactionItem {
            val category = data.category(t.categoryId)
            val source = data.account(t.accountId)?.name ?: data.card(t.cardId)?.nickname ?: "—"
            val destination = data.account(t.destinationAccountId)?.name ?: data.card(t.destinationCardId)?.let { "Fatura ${it.nickname}" }
            return TransactionItem(
                id = t.id,
                description = t.description,
                amountCents = t.amountCents,
                type = t.type,
                date = t.date,
                categoryName = category?.name,
                categoryIcon = category?.icon,
                categoryColor = category?.color,
                sourceName = if (destination != null) "$source → $destination" else source,
                paid = t.paid,
                installmentLabel = t.installment?.let { "${it.number}/${it.total}" },
                fromNotification = t.source == TransactionSource.NOTIFICATION,
                tag = data.commitment(t.commitmentId)?.kind?.takeIf { it != CommitmentKind.FIXED }?.label(),
                methodLabel = t.method?.label(),
            )
        }
    }
}

@Composable
fun TransactionRow(
    item: TransactionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FenvorTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Editar lançamento", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(
            icon = item.categoryIcon?.drawable() ?: R.drawable.ic_swap_horiz,
            tint = item.categoryColor?.let(::Color) ?: colors.slate,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.description, style = MaterialTheme.typography.titleSmall, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.fromNotification) {
                    Icon(
                        painterResource(R.drawable.ic_notifications),
                        contentDescription = "Registrado pela notificação do banco",
                        tint = colors.accent2,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                if (item.tag != null) {
                    Badge(item.tag, BadgeTone.Neutral)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    listOfNotNull(item.categoryName, item.methodLabel, item.sourceName, item.installmentLabel).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.faint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            AmountText(
                cents = item.signedCents,
                style = MaterialTheme.typography.titleSmall,
                color = item.type.color(),
                signed = item.type != TransactionType.TRANSFER,
            )
            if (!item.paid) {
                Spacer(Modifier.height(4.dp))
                Badge(if (item.fixedId != null) "Previsto" else "Pendente", BadgeTone.Warn)
            }
        }
    }
}
