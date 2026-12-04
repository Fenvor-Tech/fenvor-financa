package fenvor.financa.feature.wallet

import fenvor.financa.core.designsystem.component.AmountText
import fenvor.financa.core.designsystem.component.drawFenvorOutline
import fenvor.financa.core.designsystem.component.fenvorMarkWidth
import fenvor.financa.core.designsystem.component.GenericCardIcon
import fenvor.financa.core.designsystem.component.InstitutionMark
import fenvor.financa.core.designsystem.component.ProgressBar
import fenvor.financa.core.designsystem.component.label
import fenvor.financa.core.format.Dates
import fenvor.financa.core.model.Account
import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Institution
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class AccountSummary(val account: Account, val balanceCents: Long) {
    /** Whether its balance adds to "Saldo geral": not hidden and not archived. */
    val inTotal: Boolean get() = !account.hideBalance && !account.archived

    companion object {
        /** Every account, the archived ones last. */
        fun all(data: FinanceData): List<AccountSummary> =
            data.accounts.sortedBy { it.archived }.map { AccountSummary(it, data.balanceOf(it)) }
    }
}

@Immutable
data class CardSummary(
    val card: CreditCard,
    val invoiceMonth: YearMonth,
    val invoiceCents: Long,
    val dueDate: LocalDate,
    /** Limit taken: everything still owed, future installments included. */
    val usedCents: Long = invoiceCents,
    /** The last closed invoice, and what is still owed on it (0 once paid). */
    val closedMonth: YearMonth = invoiceMonth.minusMonths(1),
    val closedDueCents: Long = 0,
) {
    val availableCents: Long get() = (card.limitCents - usedCents).coerceAtLeast(0)
    val usedFraction: Float get() = if (card.limitCents <= 0) 0f else usedCents.toFloat() / card.limitCents

    companion object {
        /** Each card (the archived ones last) with the invoice that is open on [today] and the last closed one. */
        fun all(data: FinanceData, today: LocalDate): List<CardSummary> = data.cards.sortedBy { it.archived }.map { card ->
            val invoiceMonth = card.invoiceMonthFor(today)
            val closed = card.invoicePaidOn(today)
            CardSummary(
                card = card,
                invoiceMonth = invoiceMonth,
                invoiceCents = data.invoiceTotal(card, invoiceMonth),
                dueDate = card.dueDateOf(invoiceMonth),
                usedCents = data.cardUsed(card, today),
                closedMonth = closed,
                closedDueCents = data.invoiceDue(card, closed),
            )
        }
    }
}

/** A saved card with its open invoice, as listed in Início and Carteira; [onPay] pays the closed one. */
@Composable
fun CardVisual(summary: CardSummary, onClick: () -> Unit, onPay: () -> Unit, modifier: Modifier = Modifier) {
    val card = summary.card
    val nickname = if (card.archived) "${card.nickname} (arquivado)" else card.nickname
    CardVisual(
        nickname, card.issuer, card.lastFourDigits, card.dueDay, card.color,
        if (card.archived) modifier.alpha(0.6f) else modifier,
        invoice = summary, onClick = onClick, onPay = onPay,
    )
}

/**
 * Credit card drawn in the card's color, with the brand mark watermark. Takes plain values so the
 * card form can preview it live, before the input is a valid [CreditCard]. With [invoice], the
 * card itself shows the open invoice, the available limit and the dates instead of the chip, and
 * is only as tall as that content (a compact card for lists) instead of a real card's proportions.
 */
@Composable
fun CardVisual(
    nickname: String,
    issuer: Institution,
    lastFourDigits: String?,
    dueDay: Int,
    color: Long,
    modifier: Modifier = Modifier,
    invoice: CardSummary? = null,
    onClick: (() -> Unit)? = null,
    onPay: () -> Unit = {},
) {
    val tint = Color(color)
    val shape = MaterialTheme.shapes.large
    val digits = lastFourDigits?.takeIf { it.isNotEmpty() }?.padEnd(4, '•') ?: "••••"
    val onCard = Color.White
    val soft = onCard.copy(alpha = 0.8f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (invoice == null) Modifier.aspectRatio(1.586f) else Modifier)
            .shadow(14.dp, shape, ambientColor = tint.copy(alpha = 0.35f), spotColor = tint.copy(alpha = 0.45f))
            .clip(shape)
            .background(Brush.linearGradient(listOf(lerp(tint, Color.White, 0.06f), lerp(tint, Color.Black, 0.18f))))
            .drawBehind {
                // Brand mark watermark, bottom end.
                val mark = size.height * 0.85f
                drawFenvorOutline(
                    Offset(size.width - fenvorMarkWidth(mark) * 0.75f, size.height * 0.28f),
                    mark,
                    Color.White.copy(alpha = 0.10f),
                    1.5.dp.toPx(),
                )
                drawCircle(Color.White.copy(alpha = 0.08f), radius = size.width * 0.45f, center = Offset(size.width * 0.05f, -size.height * 0.15f))
            }
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "Editar cartão", onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = "Cartão ${nickname.ifBlank { "sem nome" }}, ${issuer.label()}, final $digits"
            },
    ) {
        val compact = invoice != null
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = if (compact) 16.dp else 20.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        nickname.ifBlank { "Novo cartão" },
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        color = onCard,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (issuer == Institution.GENERIC) "Cartão de crédito" else issuer.label(),
                        style = MaterialTheme.typography.bodySmall,
                        color = soft,
                    )
                }
                // Ring, so a badge in the card's own color still stands out.
                InstitutionMark(
                    issuer,
                    GenericCardIcon,
                    Modifier.border(1.5.dp, onCard.copy(alpha = 0.7f), CircleShape),
                    size = if (compact) 32.dp else 36.dp,
                )
            }
            if (invoice == null) {
                Spacer(Modifier.height(16.dp))
                CardChip()
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("••••  ••••  ••••  $digits", style = MaterialTheme.typography.titleMedium, color = onCard, modifier = Modifier.weight(1f))
                    Text(
                        "VENCE ${dueDay.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = soft,
                    )
                }
            } else {
                Spacer(Modifier.height(14.dp))
                CardInvoice(invoice, digits, onCard, soft, onPay)
            }
        }
    }
}

/**
 * Bottom of a saved card: open invoice, available limit, limit used, digits and dates, and the
 * closed invoice still to pay with its "Pagar" button.
 */
@Composable
private fun CardInvoice(summary: CardSummary, digits: String, onCard: Color, soft: Color, onPay: () -> Unit) {
    Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text("Fatura de ${Dates.monthShort(summary.invoiceMonth).lowercase()}", style = MaterialTheme.typography.bodySmall, color = soft)
            AmountText(summary.invoiceCents, style = MaterialTheme.typography.titleLarge, color = onCard)
        }
        // A limit of 0 means it wasn't filled in: "R$ 0,00 disponível" would be wrong.
        val hasLimit = summary.card.limitCents > 0
        Column(horizontalAlignment = Alignment.End) {
            Text(if (hasLimit) "Disponível" else "Limite", style = MaterialTheme.typography.bodySmall, color = soft)
            if (hasLimit) {
                AmountText(summary.availableCents, style = MaterialTheme.typography.titleSmall, color = onCard)
            } else {
                Text("não definido", style = MaterialTheme.typography.titleSmall, color = onCard)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    if (summary.card.limitCents > 0) {
        ProgressBar(
            summary.usedFraction,
            contentDescription = "Limite usado: ${(summary.usedFraction * 100).toInt()}%",
            color = onCard,
            track = onCard.copy(alpha = 0.25f),
        )
    } else {
        Spacer(Modifier.height(6.dp))
    }
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("••••  $digits", style = MaterialTheme.typography.bodyMedium, color = onCard, modifier = Modifier.weight(1f))
        Text(
            "Fecha ${summary.card.closingDay.toString().padStart(2, '0')} · Vence ${Dates.dayMonth(summary.dueDate)}",
            style = MaterialTheme.typography.labelMedium,
            color = soft,
        )
    }
    if (summary.closedDueCents > 0) {
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .background(Color.Black.copy(alpha = 0.18f))
                .clickable(onClickLabel = "Pagar fatura", onClick = onPay)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Fatura de ${Dates.monthShort(summary.closedMonth).lowercase()} · vence ${Dates.dayMonth(summary.card.dueDateOf(summary.closedMonth))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = soft,
                )
                AmountText(summary.closedDueCents, style = MaterialTheme.typography.titleSmall, color = onCard)
            }
            Text("Pagar", style = MaterialTheme.typography.labelLarge, color = onCard)
        }
    }
}

@Composable
private fun CardChip() {
    val gold = Color(0xFFF3D27A)
    Box(
        Modifier
            .size(width = 38.dp, height = 28.dp)
            .drawBehind {
                val radius = CornerRadius(5.dp.toPx())
                drawRoundRect(Brush.linearGradient(listOf(gold, Color(0xFFC99A3A))), cornerRadius = radius)
                val line = Color.Black.copy(alpha = 0.18f)
                val stroke = 1.dp.toPx()
                drawLine(line, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), stroke)
                drawLine(line, Offset(size.width / 3, 0f), Offset(size.width / 3, size.height), stroke)
                drawLine(line, Offset(size.width * 2 / 3, 0f), Offset(size.width * 2 / 3, size.height), stroke)
            },
    )
}
