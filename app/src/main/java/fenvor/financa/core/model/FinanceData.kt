package fenvor.financa.core.model

import java.time.LocalDate
import java.time.YearMonth

/**
 * Everything the user has registered, as one immutable snapshot. Screens derive their state from it.
 * There are no built-in categories: the user creates each one.
 */
data class FinanceData(
    val accounts: List<Account>,
    val cards: List<CreditCard>,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val commitments: List<Commitment> = emptyList(),
) {
    /** Initial balance plus every paid transaction that moved money in or out of the account. */
    fun balanceOf(account: Account): Long =
        account.initialBalanceCents + transactions.filter { it.paid }.sumOf { it.effectOn(account.id) }

    /** Sum of the purchases on [card] that belong to the invoice closing in [invoiceMonth]. */
    fun invoiceTotal(card: CreditCard, invoiceMonth: YearMonth): Long =
        transactions.filter { it.cardId == card.id && it.invoiceMonth == invoiceMonth }.sumOf { it.amountCents }

    /** Sum of the transfers that paid [card]'s invoice closing in [invoiceMonth]. */
    fun invoicePaid(card: CreditCard, invoiceMonth: YearMonth): Long =
        transactions.filter { it.destinationCardId == card.id && it.invoiceMonth == invoiceMonth }.sumOf { it.amountCents }

    /** What is still owed on that invoice. */
    fun invoiceDue(card: CreditCard, invoiceMonth: YearMonth): Long =
        (invoiceTotal(card, invoiceMonth) - invoicePaid(card, invoiceMonth)).coerceAtLeast(0)

    /**
     * Limit taken on [today]: what is still owed on the invoices not yet due, future installments
     * included. An invoice past its due date counts as paid, so a payment the app never saw doesn't
     * hold the limit forever.
     */
    fun cardUsed(card: CreditCard, today: LocalDate): Long =
        transactions.filter { it.cardId == card.id }.mapNotNull { it.invoiceMonth }.toSet()
            .filter { !card.dueDateOf(it).isBefore(today) }
            .sumOf { invoiceDue(card, it) }

    fun inMonth(month: YearMonth): List<Transaction> = transactions.filter { YearMonth.from(it.date) == month }

    /** Income and expense totals of [month], by transaction date. Transfers count as neither. */
    fun totals(month: YearMonth): Pair<Long, Long> {
        val list = inMonth(month)
        return list.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents } to
            list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
    }

    fun category(id: Long?): Category? = categories.firstOrNull { it.id == id }

    fun account(id: Long?): Account? = accounts.firstOrNull { it.id == id }

    fun card(id: Long?): CreditCard? = cards.firstOrNull { it.id == id }

    /** The accounts and cards in use. Archived ones stay out of totals and pickers, but the history still names them. */
    val activeAccounts: List<Account> get() = accounts.filter { !it.archived }
    val activeCards: List<CreditCard> get() = cards.filter { !it.archived }

    fun commitment(id: Long?): Commitment? = commitments.firstOrNull { it.id == id }

    /** FIXED commitments with no transaction yet in [month]: still expected that month. */
    fun pendingFixed(month: YearMonth): List<Commitment> = commitments.filter { c ->
        c.kind == CommitmentKind.FIXED && c.startMonth <= month &&
            transactions.none { it.commitmentId == c.id && YearMonth.from(it.date) == month }
    }

    /**
     * Transactions of [month] not linked to anything that could be fixed item [c]'s occurrence: same type,
     * same account or card, closest amount first.
     */
    fun fixedCandidates(c: Commitment, month: YearMonth): List<Transaction> =
        inMonth(month)
            .filter { it.commitmentId == null && it.type == c.type && it.accountId == c.accountId && it.cardId == c.cardId }
            .sortedBy { kotlin.math.abs(it.amountCents - c.amountCents) }
            .take(MAX_CANDIDATES)

    /** The installments of plan [c] still saved, in order. */
    fun installmentsOf(c: Commitment): List<Transaction> =
        transactions.filter { it.commitmentId == c.id }.sortedBy { it.installment?.number ?: 0 }

    /**
     * Whether an installment no longer has to be paid: paid, when it comes out of an account; on a
     * card, once it is on the invoice that is open on [today] or an earlier one.
     */
    fun isSettled(t: Transaction, today: LocalDate): Boolean {
        val card = card(t.cardId) ?: return t.paid
        return t.invoiceMonth == null || t.invoiceMonth <= card.invoiceMonthFor(today)
    }

    /**
     * Balance expected at the end of [today]'s month, over the accounts whose balance is shown: the
     * balance now, plus unpaid transactions due by then (overdue ones too), the fixed incomes and
     * expenses not seen yet this month, and minus what is still owed on the card invoices due this month.
     */
    fun forecastEndOfMonth(today: LocalDate): Long {
        val month = YearMonth.from(today)
        val end = month.atEndOfMonth()
        val shown = activeAccounts.filter { !it.hideBalance }.map { it.id }.toSet()
        val pending = pendingFixed(month)
        var total = accounts.filter { it.id in shown }.sumOf { balanceOf(it) }
        total += transactions.filter { !it.paid && !it.date.isAfter(end) }.sumOf { t -> shown.sumOf { t.effectOn(it) } }
        total += pending.filter { it.accountId in shown }.sumOf { if (it.type == TransactionType.INCOME) it.amountCents else -it.amountCents }
        // shortcut: assumes every invoice is paid from a shown account; ask which account when cards get one.
        for (card in activeCards) {
            for (invoice in listOf(month.minusMonths(1), month)) {
                val due = card.dueDateOf(invoice)
                if (due.isBefore(today) || due.isAfter(end)) continue
                val fixedOnIt = pending.filter { it.cardId == card.id && card.invoiceMonthFor(it.dueIn(month)) == invoice }
                total -= invoiceDue(card, invoice) + fixedOnIt.sumOf { it.amountCents }
            }
        }
        return total
    }

    companion object {
        private const val MAX_CANDIDATES = 5

        val Empty = FinanceData(emptyList(), emptyList(), emptyList(), emptyList())
    }
}

/** How much this transaction moves account [accountId]'s balance, whether paid or not. */
private fun Transaction.effectOn(accountId: Long): Long = when {
    this.accountId == accountId && type == TransactionType.INCOME -> amountCents
    this.accountId == accountId -> -amountCents
    destinationAccountId == accountId -> amountCents
    else -> 0L
}
