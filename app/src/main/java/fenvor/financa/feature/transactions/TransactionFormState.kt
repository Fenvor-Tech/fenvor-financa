package fenvor.financa.feature.transactions

import fenvor.financa.core.model.Account
import fenvor.financa.core.model.Category
import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Installment
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionSource
import fenvor.financa.core.model.TransactionType
import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.YearMonth

/** Where the money comes from (or goes to, for income and a transfer's destination: a card there pays its invoice). */
sealed interface MoneySource {
    val id: Long

    data class OfAccount(override val id: Long) : MoneySource

    data class OfCard(override val id: Long) : MoneySource
}

/** Whether a new transaction happens once, every month (salary, a service) or in installments. */
enum class Repeat { NONE, MONTHLY, INSTALLMENTS }

@Immutable
data class TransactionFormUiState(
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountCents: Long = 0,
    val description: String = "",
    val categoryId: Long? = null,
    val source: MoneySource? = null,
    val destination: MoneySource? = null,
    val date: LocalDate,
    val paid: Boolean = true,
    val repeat: Repeat = Repeat.NONE,
    /** For [Repeat.INSTALLMENTS]: a purchase, a financing or a consortium. */
    val planKind: CommitmentKind = CommitmentKind.PURCHASE,
    val installments: Int = 1,
    /** Installments already paid before registering the plan. */
    val paidBefore: Int = 0,
    /** Installments paid off early: the last ones, which are then not saved. */
    val anticipated: Int = 0,
    /** Text the bank notification carries ("Netflix"); empty means the description. */
    val keyword: String = "",
    val categories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val cards: List<CreditCard> = emptyList(),
    /** The transaction being edited, so saving keeps what the form doesn't show (installment, origin). */
    val original: Transaction? = null,
    /** Registering this month's occurrence of a fixed item: the new transaction belongs to it. */
    val commitmentId: Long? = null,
) {
    /** Only a new income or expense can repeat; an existing occurrence is edited alone. */
    val allowsRepeat: Boolean get() = original == null && commitmentId == null && type != TransactionType.TRANSFER

    val repeats: Repeat get() = if (allowsRepeat) repeat else Repeat.NONE

    /** A purchase's amount is its total, split among the installments; otherwise it is each month's. */
    val amountIsTotal: Boolean get() = repeats == Repeat.INSTALLMENTS && planKind == CommitmentKind.PURCHASE

    val installmentCents: Long get() = if (amountIsTotal) amountCents / installments else amountCents

    /** Installments still to pay, saved as transactions. */
    val remainingInstallments: Int get() = installments - paidBefore - anticipated

    val canSave: Boolean
        get() = amountCents > 0 && source != null &&
            (type != TransactionType.TRANSFER || destination != null && destination != source) &&
            (repeats != Repeat.INSTALLMENTS || installments >= 2 && remainingInstallments >= 1 && installmentCents > 0)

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
                destination = t.destinationAccountId?.let { MoneySource.OfAccount(it) } ?: t.destinationCardId?.let { MoneySource.OfCard(it) },
                date = t.date,
                paid = t.paid,
                installments = t.installment?.total ?: 1,
            )
        }

        /** Registering fixed item [commitmentId]'s occurrence expected on [date], filled in with what was registered. */
        fun forFixed(data: FinanceData, commitmentId: Long, date: LocalDate, today: LocalDate): TransactionFormUiState {
            val base = from(data, null, today)
            val c = data.commitment(commitmentId) ?: return base
            return base.copy(
                commitmentId = c.id,
                type = c.type,
                amountCents = c.amountCents,
                description = c.description,
                categoryId = c.categoryId,
                source = c.accountId?.let { MoneySource.OfAccount(it) } ?: c.cardId?.let { MoneySource.OfCard(it) },
                date = date,
            )
        }

        /** Paying [cardId]'s last closed invoice: a transfer of what is still owed, from the card's payment account. */
        fun forInvoice(data: FinanceData, cardId: Long, today: LocalDate): TransactionFormUiState {
            val base = from(data, null, today)
            val card = data.card(cardId) ?: return base
            return base.copy(
                type = TransactionType.TRANSFER,
                description = "Fatura ${card.nickname}",
                amountCents = data.invoiceDue(card, card.invoicePaidOn(today)),
                source = card.paymentAccountId?.let { MoneySource.OfAccount(it) },
                destination = MoneySource.OfCard(card.id),
            )
        }
    }
}

/** What saving the form writes: the transactions, and the [commitment] they belong to when it repeats. */
data class FormSave(val commitment: Commitment?, val transactions: List<Transaction>)

/**
 * What to save: the edited transaction or a new one. Repeating every month, also the [Commitment];
 * this month's transaction is saved only when already paid, otherwise it stays pending until the
 * notification arrives. In installments, the plan and one transaction per installment still to pay,
 * one month apart from [date] (the next one's), sharing [groupId]; a purchase's total is split evenly,
 * the cents left over in the first. Card purchases get the invoice of their date, and a transfer to a
 * card pays the last closed one, unless an edit keeps the same card and date.
 */
fun TransactionFormUiState.toSave(groupId: Long): FormSave {
    val src = checkNotNull(source) { "canSave requires a source" }
    val card = (src as? MoneySource.OfCard)?.let { s -> cards.first { it.id == s.id } }
    val toCard = (destination as? MoneySource.OfCard)?.takeIf { type == TransactionType.TRANSFER }?.let { d -> cards.first { it.id == d.id } }
    val invoice = original?.invoiceMonth?.takeIf { (original.cardId ?: original.destinationCardId) == (card ?: toCard)?.id && original.date == date }
        ?: card?.invoiceMonthFor(date)
        ?: toCard?.invoicePaidOn(date)
    val base = Transaction(
        id = original?.id ?: 0,
        description = description.trim().ifEmpty { categories.firstOrNull { it.id == categoryId }?.name ?: type.defaultDescription() },
        amountCents = amountCents,
        type = type,
        date = date,
        categoryId = categoryId.takeIf { type != TransactionType.TRANSFER },
        accountId = (src as? MoneySource.OfAccount)?.id,
        cardId = card?.id,
        destinationAccountId = (destination as? MoneySource.OfAccount)?.id.takeIf { type == TransactionType.TRANSFER },
        destinationCardId = toCard?.id,
        paid = paid,
        invoiceMonth = invoice,
        installment = original?.installment,
        notes = original?.notes,
        source = original?.source ?: TransactionSource.MANUAL,
        commitmentId = original?.commitmentId ?: commitmentId,
        method = original?.method,
    )
    if (repeats == Repeat.NONE) return FormSave(null, listOf(base))
    val commitment = Commitment(
        id = 0,
        kind = if (repeats == Repeat.MONTHLY) CommitmentKind.FIXED else planKind,
        type = type,
        description = base.description,
        keyword = keyword.trim().ifEmpty { base.description },
        amountCents = installmentCents,
        dayOfMonth = date.dayOfMonth,
        categoryId = base.categoryId,
        accountId = base.accountId,
        cardId = base.cardId,
        startMonth = YearMonth.from(date),
        totalInstallments = installments.takeIf { repeats == Repeat.INSTALLMENTS },
        paidBefore = if (repeats == Repeat.INSTALLMENTS) paidBefore else 0,
        anticipated = if (repeats == Repeat.INSTALLMENTS) anticipated else 0,
    )
    if (repeats == Repeat.MONTHLY) return FormSave(commitment, if (paid) listOf(base) else emptyList())
    val leftover = if (amountIsTotal) amountCents - installmentCents * installments else 0
    val first = paidBefore + 1
    val rows = (first..installments - anticipated).map { n ->
        val offset = (n - first).toLong()
        base.copy(
            amountCents = installmentCents + if (n == 1) leftover else 0,
            date = date.plusMonths(offset),
            invoiceMonth = invoice?.plusMonths(offset),
            // From an account, only the first can already be paid; the others are still to come.
            paid = paid && (card != null || n == first),
            installment = Installment(n, installments, groupId),
        )
    }
    return FormSave(commitment, rows)
}

private fun TransactionType.defaultDescription() = when (this) {
    TransactionType.EXPENSE -> "Despesa"
    TransactionType.INCOME -> "Receita"
    TransactionType.TRANSFER -> "Transferência"
}

sealed interface TransactionFormAction {
    data class SetType(val type: TransactionType) : TransactionFormAction
    data class SetAmount(val cents: Long) : TransactionFormAction
    data class SetDescription(val text: String) : TransactionFormAction
    data class SelectCategory(val id: Long?) : TransactionFormAction
    data class SelectSource(val source: MoneySource) : TransactionFormAction
    data class SelectDestination(val destination: MoneySource) : TransactionFormAction
    data class SetDate(val date: LocalDate) : TransactionFormAction
    data class SetPaid(val paid: Boolean) : TransactionFormAction
    data class SetRepeat(val repeat: Repeat) : TransactionFormAction
    data class SetPlanKind(val kind: CommitmentKind) : TransactionFormAction
    data class SetInstallments(val count: Int) : TransactionFormAction
    data class SetPaidBefore(val count: Int) : TransactionFormAction
    data class SetAnticipated(val count: Int) : TransactionFormAction
    data class SetKeyword(val text: String) : TransactionFormAction
}

/** Long enough for a 35-year financing. */
const val MAX_INSTALLMENTS = 420
private const val MAX_DESCRIPTION = 80
private const val MAX_KEYWORD = 40

/**
 * Applies one user action. Pure: it keeps the form consistent (a category must match the type,
 * income can't go to a card nor be in installments, a transfer neither repeats nor targets its own source).
 */
fun TransactionFormUiState.reduce(action: TransactionFormAction): TransactionFormUiState = when (action) {
    is TransactionFormAction.SetType -> {
        val type = action.type
        val keptSource = source?.takeIf { it is MoneySource.OfAccount || type == TransactionType.EXPENSE }
        copy(
            type = type,
            categoryId = categoryId?.takeIf { id -> categories.any { it.id == id && it.type == type } },
            source = keptSource,
            destination = destination?.takeIf { type == TransactionType.TRANSFER },
            repeat = when {
                type == TransactionType.TRANSFER -> Repeat.NONE
                type == TransactionType.INCOME && repeat == Repeat.INSTALLMENTS -> Repeat.MONTHLY
                else -> repeat
            },
        )
    }
    is TransactionFormAction.SetAmount -> copy(amountCents = action.cents)
    is TransactionFormAction.SetDescription -> copy(description = action.text.take(MAX_DESCRIPTION))
    is TransactionFormAction.SelectCategory -> copy(categoryId = action.id)
    is TransactionFormAction.SelectSource -> copy(
        source = action.source,
        destination = destination?.takeIf { it != action.source },
    )
    is TransactionFormAction.SelectDestination -> copy(destination = action.destination)
    is TransactionFormAction.SetDate -> copy(date = action.date)
    is TransactionFormAction.SetPaid -> copy(paid = action.paid)
    is TransactionFormAction.SetRepeat -> copy(
        repeat = action.repeat,
        installments = if (action.repeat == Repeat.INSTALLMENTS) installments.coerceAtLeast(2) else installments,
    )
    is TransactionFormAction.SetPlanKind -> copy(planKind = action.kind)
    is TransactionFormAction.SetInstallments -> copy(installments = action.count.coerceIn(1, MAX_INSTALLMENTS))
    is TransactionFormAction.SetPaidBefore -> copy(paidBefore = action.count.coerceIn(0, MAX_INSTALLMENTS))
    is TransactionFormAction.SetAnticipated -> copy(anticipated = action.count.coerceIn(0, MAX_INSTALLMENTS))
    is TransactionFormAction.SetKeyword -> copy(keyword = action.text.take(MAX_KEYWORD))
}
