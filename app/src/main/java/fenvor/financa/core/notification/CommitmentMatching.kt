package fenvor.financa.core.notification

import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionSource
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

// shortcut: one margin for every item (salary and bills vary, installments barely do); make it per item if users ask.
private const val FIXED_MARGIN = 0.30
private const val INSTALLMENT_MARGIN = 0.02

/**
 * The transaction to save for a notification ([text] is its title and text) that is an occurrence of
 * something the user registered as repeating, or null when it is none. It must carry the item's
 * keyword, be of its type (income or expense) and have an amount close to the expected one.
 * The next unpaid installment paid from an account is marked paid on [date]; otherwise a fixed item
 * still pending in [date]'s month gets this month's transaction, with its category, account or card.
 */
fun FinanceData.bookCommitment(parsed: ParsedNotification, text: String, date: LocalDate): Transaction? {
    val key = text.searchKey()
    fun Commitment.fits(expected: Long, margin: Double) =
        type == parsed.type && key.hasWord(keyword) && abs(parsed.amountCents - expected) <= expected * margin

    val installment = transactions
        .filter { t -> !t.paid && t.accountId != null && commitment(t.commitmentId)?.fits(t.amountCents, INSTALLMENT_MARGIN) == true }
        .minByOrNull { it.date }
    if (installment != null) {
        return installment.copy(paid = true, date = date, amountCents = parsed.amountCents, source = TransactionSource.NOTIFICATION, method = parsed.method)
    }

    val fixed = pendingFixed(YearMonth.from(date))
        .filter { it.fits(it.amountCents, FIXED_MARGIN) }
        .minByOrNull { abs(parsed.amountCents - it.amountCents) }
        ?: return null
    return Transaction(
        id = 0,
        description = fixed.description,
        amountCents = parsed.amountCents,
        type = fixed.type,
        date = date,
        categoryId = fixed.categoryId,
        accountId = fixed.accountId,
        cardId = fixed.cardId,
        invoiceMonth = card(fixed.cardId)?.invoiceMonthFor(date),
        source = TransactionSource.NOTIFICATION,
        commitmentId = fixed.id,
        method = parsed.method,
    )
}
