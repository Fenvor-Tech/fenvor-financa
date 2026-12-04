package fenvor.financa.core.notification

import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionSource
import fenvor.financa.core.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs

// shortcut: one margin for every item (salary and bills vary, installments barely do); make it per item if users ask.
private const val FIXED_MARGIN = 0.30
private const val INSTALLMENT_MARGIN = 0.02
private const val LOOSE_MARGIN = 0.05
private const val LOOSE_DAYS = 5L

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

/**
 * [t] as the occurrence of the fixed item it most likely is when nothing named it (a salary notification
 * without the keyword, a bill typed by hand): the only fixed item still pending that month of the same
 * type, on the same account or card, within 5% of its amount and 5 days of its due day. It gets the
 * item's category if it has none, and with [itemDescription] its description too. Otherwise [t] unchanged.
 */
fun FinanceData.linkFixed(t: Transaction, itemDescription: Boolean = false): Transaction {
    if (t.commitmentId != null || t.type == TransactionType.TRANSFER) return t
    val month = YearMonth.from(t.date)
    val c = pendingFixed(month).singleOrNull { c ->
        c.type == t.type && c.accountId == t.accountId && c.cardId == t.cardId &&
            abs(t.amountCents - c.amountCents) <= c.amountCents * LOOSE_MARGIN &&
            abs(ChronoUnit.DAYS.between(c.dueIn(month), t.date)) <= LOOSE_DAYS
    } ?: return t
    return t.copy(
        commitmentId = c.id,
        categoryId = t.categoryId ?: c.categoryId,
        description = if (itemDescription) c.description else t.description,
    )
}
