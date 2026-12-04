package fenvor.financa.core.notification

import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionSource
import fenvor.financa.core.model.TransactionType
import java.time.LocalDate

/**
 * The transaction to record for a notification of an app linked to [accountId] and [cardId], or
 * null when it has nowhere to go. A purchase naming a card's final digits goes to that card; a
 * credit purchase (or any purchase, for an app with no account) to the app's card; everything else,
 * incomes included, to the app's account.
 */
fun ParsedNotification.toTransaction(
    date: LocalDate,
    accountId: Long?,
    cardId: Long?,
    cards: List<CreditCard>,
    fallbackDescription: String,
): Transaction? {
    val card = when {
        type == TransactionType.INCOME -> null
        else -> cards.firstOrNull { it.lastFourDigits != null && it.lastFourDigits in digitGroups }
            ?: cards.firstOrNull { it.id == cardId }?.takeIf { mentionsCredit || accountId == null }
    }
    if (card == null && accountId == null) return null
    return Transaction(
        id = 0,
        description = description ?: fallbackDescription,
        amountCents = amountCents,
        type = type,
        date = date,
        categoryId = null,
        accountId = if (card == null) accountId else null,
        cardId = card?.id,
        invoiceMonth = card?.invoiceMonthFor(date),
        source = TransactionSource.NOTIFICATION,
    )
}
