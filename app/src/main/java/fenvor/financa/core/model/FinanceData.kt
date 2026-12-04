package fenvor.financa.core.model

import java.time.YearMonth

/**
 * Everything the user has registered, as one immutable snapshot. Screens derive their state from it.
 * Until the Room database arrives (next phase) the app starts from [Empty]: nothing registered.
 * There are no built-in categories either: the user creates each one.
 */
data class FinanceData(
    val accounts: List<Account>,
    val cards: List<CreditCard>,
    val categories: List<Category>,
    val transactions: List<Transaction>,
) {
    /** Initial balance plus every paid transaction that moved money in or out of the account. */
    fun balanceOf(account: Account): Long = account.initialBalanceCents + transactions
        .filter { it.paid }
        .sumOf { t ->
            when {
                t.accountId == account.id && t.type == TransactionType.INCOME -> t.amountCents
                t.accountId == account.id -> -t.amountCents
                t.destinationAccountId == account.id -> t.amountCents
                else -> 0L
            }
        }

    /** Sum of the purchases on [card] that belong to the invoice closing in [invoiceMonth]. */
    fun invoiceTotal(card: CreditCard, invoiceMonth: YearMonth): Long =
        transactions.filter { it.cardId == card.id && it.invoiceMonth == invoiceMonth }.sumOf { it.amountCents }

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

    companion object {
        val Empty = FinanceData(emptyList(), emptyList(), emptyList(), emptyList())
    }
}

