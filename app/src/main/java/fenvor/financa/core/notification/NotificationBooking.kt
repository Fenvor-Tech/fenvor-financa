package fenvor.financa.core.notification

import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.PaymentMethod
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionSource
import fenvor.financa.core.model.TransactionType
import java.time.LocalDate

/**
 * The transaction to record for a notification of an app linked to [accountId] and [cardId], or
 * null when it has nowhere to go. A purchase naming a card's final digits goes to that card; a
 * credit purchase (or any purchase, for an app with no account) to the app's card; everything else,
 * incomes included, to the app's account. An invoice payment is a transfer from the account to the
 * card it names (or the app's card, or the one card paid from that account); with no card found it
 * is recorded as an expense, as before.
 */
fun ParsedNotification.toTransaction(
    date: LocalDate,
    accountId: Long?,
    cardId: Long?,
    cards: List<CreditCard>,
    fallbackDescription: String,
): Transaction? {
    if (paysInvoice) {
        val paid = cards.firstOrNull { it.lastFourDigits != null && it.lastFourDigits in digitGroups }
            ?: cards.firstOrNull { it.id == cardId }
            ?: cards.singleOrNull { accountId != null && it.paymentAccountId == accountId }
        val from = accountId ?: paid?.paymentAccountId
        if (paid != null && from != null) {
            return Transaction(
                id = 0,
                description = "Fatura ${paid.nickname}",
                amountCents = amountCents,
                type = TransactionType.TRANSFER,
                date = date,
                categoryId = null,
                accountId = from,
                cardId = null,
                destinationCardId = paid.id,
                invoiceMonth = paid.invoicePaidOn(date),
                source = TransactionSource.NOTIFICATION,
            )
        }
    }
    val card = when {
        type == TransactionType.INCOME -> null
        // Debit, Pix, TED, saque and boleto leave the account, even when the card's final is in the text
        // (debit and credit are often the same plastic).
        method in AccountMethods && accountId != null -> null
        else -> cards.firstOrNull { it.lastFourDigits != null && it.lastFourDigits in digitGroups }
            ?: cards.firstOrNull { it.id == cardId }?.takeIf { method == PaymentMethod.CREDIT || accountId == null }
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
        method = method,
    )
}

/** Ways of paying that always come out of (or into) an account, never a credit card. */
private val AccountMethods = setOf(
    PaymentMethod.PIX, PaymentMethod.TRANSFER, PaymentMethod.DEBIT, PaymentMethod.WITHDRAWAL, PaymentMethod.BOLETO,
)

/** Ways of moving money that can be the two halves of a move between the user's own accounts. */
private val MoveMethods = setOf(PaymentMethod.PIX, PaymentMethod.TRANSFER)

/**
 * [saved] and [new] as one transfer when they are the two halves of the user moving money between
 * their own accounts: a Pix or TED out of one account and the same amount into another. The
 * transfer keeps [saved]'s id, so saving it replaces that transaction; [new] is not saved.
 * shortcut: a stranger's Pix of the same amount landing within the window also pairs; ask the user
 * (or match their own name) if that turns up.
 */
fun ownTransfer(saved: Transaction, new: Transaction): Transaction? {
    val out = listOf(saved, new).firstOrNull { it.type == TransactionType.EXPENSE } ?: return null
    val into = listOf(saved, new).firstOrNull { it.type == TransactionType.INCOME } ?: return null
    val moves = listOf(out, into).all {
        it.method in MoveMethods && it.accountId != null && it.commitmentId == null && it.source == TransactionSource.NOTIFICATION
    }
    if (!moves || out.amountCents != into.amountCents || out.accountId == into.accountId) return null
    return out.copy(
        id = saved.id,
        description = "Transferência entre contas",
        type = TransactionType.TRANSFER,
        categoryId = null,
        destinationAccountId = into.accountId,
        paid = true,
    )
}

/** Whether [t] could be one half of a move between the user's accounts, to remember for a while. */
fun isMoveHalf(t: Transaction): Boolean =
    t.method in MoveMethods && t.accountId != null && t.commitmentId == null && t.type != TransactionType.TRANSFER
