package fenvor.financa.feature.transactions

import fenvor.financa.core.format.Money
import fenvor.financa.core.model.Account
import fenvor.financa.core.model.Category
import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Installment
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionSource
import fenvor.financa.core.model.TransactionType
import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** Where the money comes from (or goes to, for income). */
sealed interface MoneySource {
    val id: Long

    data class OfAccount(override val id: Long) : MoneySource

    data class OfCard(override val id: Long) : MoneySource
}

@Immutable
data class TransactionFormUiState(
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountCents: Long = 0,
    val description: String = "",
    val categoryId: Long? = null,
    val source: MoneySource? = null,
    val destinationAccountId: Long? = null,
    val date: LocalDate,
    val paid: Boolean = true,
    val installments: Int = 1,
    val categories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val cards: List<CreditCard> = emptyList(),
    /** The transaction being edited, so saving keeps what the form doesn't show (installment, origin). */
    val original: Transaction? = null,
) {
    /** Installments only make sense for a new card purchase; an existing installment is edited alone. */
    val allowsInstallments: Boolean get() = original == null && type == TransactionType.EXPENSE && source is MoneySource.OfCard

    val canSave: Boolean
        get() = amountCents > 0 && source != null && when (type) {
            TransactionType.TRANSFER -> destinationAccountId != null && destinationAccountId != source.id
            else -> categoryId != null
        }

    companion object {
        /** New transaction, or the form filled with transaction [id] when it exists. */
        fun from(data: FinanceData, id: Long?, today: LocalDate): TransactionFormUiState {
            val base = TransactionFormUiState(date = today, categories = data.categories, accounts = data.accounts, cards = data.cards)
            val t = data.transactions.firstOrNull { it.id == id } ?: return base
            return base.copy(
                original = t,
                editingId = t.id,
                type = t.type,
                amountCents = t.amountCents,
                description = t.description,
                categoryId = t.categoryId,
                source = t.accountId?.let { MoneySource.OfAccount(it) } ?: t.cardId?.let { MoneySource.OfCard(it) },
                destinationAccountId = t.destinationAccountId,
                date = t.date,
                paid = t.paid,
                installments = t.installment?.total ?: 1,
            )
        }
    }
}

/**
 * The transactions to save: the edited one, a new one, or one per installment of a new card purchase
 * (the total split evenly, the cents left over in the first; one month apart, sharing [groupId]).
 * Card purchases get the invoice of their date, unless an edit keeps the same card and date.
 */
fun TransactionFormUiState.toTransactions(groupId: Long): List<Transaction> {
    val src = checkNotNull(source) { "canSave requires a source" }
    val card = (src as? MoneySource.OfCard)?.let { s -> cards.first { it.id == s.id } }
    val invoice = original?.invoiceMonth?.takeIf { original.cardId == card?.id && original.date == date }
        ?: card?.invoiceMonthFor(date)
    val base = Transaction(
        id = original?.id ?: 0,
        description = description.trim().ifEmpty { categories.firstOrNull { it.id == categoryId }?.name ?: type.defaultDescription() },
        amountCents = amountCents,
        type = type,
        date = date,
        categoryId = categoryId.takeIf { type != TransactionType.TRANSFER },
        accountId = (src as? MoneySource.OfAccount)?.id,
        cardId = card?.id,
        destinationAccountId = destinationAccountId.takeIf { type == TransactionType.TRANSFER },
        paid = paid,
        invoiceMonth = invoice,
        installment = original?.installment,
        notes = original?.notes,
        source = original?.source ?: TransactionSource.MANUAL,
    )
    if (original != null || installments <= 1 || card == null) return listOf(base)
    val share = amountCents / installments
    val leftover = amountCents - share * installments
    return (0 until installments).map { i ->
        base.copy(
            amountCents = share + if (i == 0) leftover else 0,
            date = date.plusMonths(i.toLong()),
            invoiceMonth = invoice?.plusMonths(i.toLong()),
            installment = Installment(i + 1, installments, groupId),
        )
    }
}

private fun TransactionType.defaultDescription() = when (this) {
    TransactionType.EXPENSE -> "Despesa"
    TransactionType.INCOME -> "Receita"
    TransactionType.TRANSFER -> "Transferência"
}

sealed interface TransactionFormAction {
    data class SetType(val type: TransactionType) : TransactionFormAction
    data class Digit(val digit: Int) : TransactionFormAction
    data object Backspace : TransactionFormAction
    data class SetDescription(val text: String) : TransactionFormAction
    data class SelectCategory(val id: Long) : TransactionFormAction
    data class SelectSource(val source: MoneySource) : TransactionFormAction
    data class SelectDestination(val accountId: Long) : TransactionFormAction
    data class SetDate(val date: LocalDate) : TransactionFormAction
    data class SetPaid(val paid: Boolean) : TransactionFormAction
    data class SetInstallments(val count: Int) : TransactionFormAction
}

const val MAX_INSTALLMENTS = 48
private const val MAX_DESCRIPTION = 80

/**
 * Applies one user action. Pure: it keeps the form consistent (a category must match the type,
 * income can't go to a card, only card purchases have installments, a transfer can't target its own source).
 */
fun TransactionFormUiState.reduce(action: TransactionFormAction): TransactionFormUiState = when (action) {
    is TransactionFormAction.SetType -> {
        val type = action.type
        val keptSource = source?.takeIf { it is MoneySource.OfAccount || type == TransactionType.EXPENSE }
        copy(
            type = type,
            categoryId = categoryId?.takeIf { id -> categories.any { it.id == id && it.type == type } },
            source = keptSource,
            destinationAccountId = destinationAccountId?.takeIf { type == TransactionType.TRANSFER },
            installments = if (type == TransactionType.EXPENSE && keptSource is MoneySource.OfCard) installments else 1,
        )
    }
    is TransactionFormAction.Digit -> copy(amountCents = Money.appendDigit(amountCents, action.digit))
    TransactionFormAction.Backspace -> copy(amountCents = Money.dropDigit(amountCents))
    is TransactionFormAction.SetDescription -> copy(description = action.text.take(MAX_DESCRIPTION))
    is TransactionFormAction.SelectCategory -> copy(categoryId = action.id)
    is TransactionFormAction.SelectSource -> copy(
        source = action.source,
        installments = if (action.source is MoneySource.OfCard) installments else 1,
        destinationAccountId = destinationAccountId?.takeIf { it != action.source.id || action.source !is MoneySource.OfAccount },
    )
    is TransactionFormAction.SelectDestination -> copy(destinationAccountId = action.accountId)
    is TransactionFormAction.SetDate -> copy(date = action.date)
    is TransactionFormAction.SetPaid -> copy(paid = action.paid)
    is TransactionFormAction.SetInstallments -> copy(installments = action.count.coerceIn(1, MAX_INSTALLMENTS))
}
