package fenvor.financa.core.model

import java.time.LocalDate
import java.time.YearMonth

/*
 * Pure domain models. Amounts are always Long cents (never Double) and always positive:
 * the direction comes from TransactionType. Colors are stored as ARGB Longs.
 * core/data maps the Room entities to these.
 */

/**
 * [initialBalanceCents] may be negative (an overdrawn account). With [hideBalance] the account's
 * balance is masked and left out of the overall balance.
 */
data class Account(
    val id: Long,
    val name: String,
    val institution: Institution,
    val initialBalanceCents: Long,
    val hideBalance: Boolean = false,
    val archived: Boolean = false,
)

/** The bank behind an account or card, shown as its logo; GENERIC is a plain icon. */
enum class Institution { GENERIC, NUBANK, ITAU, BRADESCO, BANCO_DO_BRASIL, CAIXA, SANTANDER, INTER, C6, VIACREDI }

/**
 * Identifies a credit card. It never holds the full number, expiry or CVV:
 * [lastFourDigits] is optional and exists only to match bank notifications ("final 4821").
 */
data class CreditCard(
    val id: Long,
    val nickname: String,
    val issuer: Institution,
    val lastFourDigits: String?,
    val limitCents: Long,
    val closingDay: Int,
    val dueDay: Int,
    val paymentAccountId: Long?,
    val color: Long,
    /** Hidden from the lists and pickers; its purchases stay in the history. */
    val archived: Boolean = false,
) {
    init {
        require(lastFourDigits == null || (lastFourDigits.length == 4 && lastFourDigits.all(Char::isDigit))) {
            "lastFourDigits must be exactly 4 digits"
        }
        require(closingDay in 1..31 && dueDay in 1..31) { "closingDay and dueDay must be 1..31" }
    }

    /**
     * Invoice a purchase made on [date] belongs to, named by the month in which that invoice closes.
     * Purchases on or after the closing day go to the next invoice. Short months clamp the closing
     * day to their last day (closing day 31 closes on Feb 28).
     */
    fun invoiceMonthFor(date: LocalDate): YearMonth {
        val month = YearMonth.from(date)
        val closingThisMonth = minOf(closingDay, month.lengthOfMonth())
        return if (date.dayOfMonth >= closingThisMonth) month.plusMonths(1) else month
    }

    /**
     * Invoice a payment made on [date] goes to: the last one that has closed.
     * shortcut: a payment made before the closing day (paying ahead) also goes to the last closed one; add a choice if users pay ahead.
     */
    fun invoicePaidOn(date: LocalDate): YearMonth = invoiceMonthFor(date).minusMonths(1)

    /** Due date of the invoice that closes in [invoiceMonth]. A due day before the closing day falls in the following month. */
    fun dueDateOf(invoiceMonth: YearMonth): LocalDate {
        val dueMonth = if (dueDay <= closingDay) invoiceMonth.plusMonths(1) else invoiceMonth
        return dueMonth.atDay(minOf(dueDay, dueMonth.lengthOfMonth()))
    }
}

enum class TransactionType { EXPENSE, INCOME, TRANSFER }

/** Stable keys stored in the database; the UI maps each one to an icon. */
enum class CategoryIcon {
    FOOD, GROCERIES, TRANSPORT, HOME, HEALTH, EDUCATION, LEISURE, CLOTHING,
    BILLS, PETS, TRAVEL, SALARY, FREELANCE, GIFT, INVESTMENT, OTHER,
}

data class Category(
    val id: Long,
    val name: String,
    val icon: CategoryIcon,
    val color: Long,
    /** EXPENSE or INCOME; transfers have no category. */
    val type: TransactionType,
)

enum class TransactionSource { MANUAL, NOTIFICATION }

/** How the money moved, as the bank's notification says. TRANSFER is a TED or DOC. */
enum class PaymentMethod { PIX, TRANSFER, DEBIT, CREDIT, WITHDRAWAL, BOLETO }

data class Installment(val number: Int, val total: Int, val groupId: Long)

/** FIXED repeats every month with no end (salary, a streaming service); the others are installment plans. */
enum class CommitmentKind { FIXED, PURCHASE, FINANCING, CONSORTIUM }

/**
 * Money that comes in or goes out every month. A FIXED one is pending each month until a transaction
 * of it shows up that month. A plan's remaining installments are saved as transactions up front;
 * [paidBefore] were paid before it was registered and [anticipated] were paid off early (the last ones).
 * A bank notification containing [keyword], with an amount close to [amountCents], is booked as its
 * occurrence instead of a new transaction.
 */
data class Commitment(
    val id: Long,
    val kind: CommitmentKind,
    val type: TransactionType,
    val description: String,
    val keyword: String,
    /** Each month's amount, or each installment's. */
    val amountCents: Long,
    val dayOfMonth: Int,
    val categoryId: Long?,
    val accountId: Long?,
    val cardId: Long?,
    val startMonth: YearMonth,
    val totalInstallments: Int? = null,
    val paidBefore: Int = 0,
    val anticipated: Int = 0,
) {
    init {
        require(amountCents > 0) { "amountCents must be positive" }
        require(dayOfMonth in 1..31) { "dayOfMonth must be 1..31" }
        require((accountId == null) != (cardId == null)) { "a commitment uses exactly one account or one card" }
        require(type != TransactionType.TRANSFER) { "transfers don't repeat" }
        require((kind == CommitmentKind.FIXED) == (totalInstallments == null)) { "only plans have installments" }
    }

    /** When the occurrence of [month] is due; short months clamp the day (31 → Feb 28). */
    fun dueIn(month: YearMonth): LocalDate = month.atDay(minOf(dayOfMonth, month.lengthOfMonth()))
}

data class Transaction(
    val id: Long,
    val description: String,
    val amountCents: Long,
    val type: TransactionType,
    val date: LocalDate,
    val categoryId: Long?,
    val accountId: Long?,
    val cardId: Long?,
    val destinationAccountId: Long? = null,
    /** A transfer to a card pays its invoice [invoiceMonth]. */
    val destinationCardId: Long? = null,
    val paid: Boolean = true,
    /** Fixed when the purchase is recorded, so changing the card's closing day never moves old purchases. */
    val invoiceMonth: YearMonth? = null,
    val installment: Installment? = null,
    val notes: String? = null,
    val source: TransactionSource = TransactionSource.MANUAL,
    /** The fixed item or installment plan this transaction is an occurrence of. */
    val commitmentId: Long? = null,
    /** Pix, TED, débito…; null when nobody said (most manual transactions). */
    val method: PaymentMethod? = null,
) {
    init {
        require(amountCents > 0) { "amountCents must be positive" }
        require((accountId == null) != (cardId == null)) { "a transaction uses exactly one account or one card" }
        require(cardId == null || invoiceMonth != null) { "card purchases need an invoiceMonth" }
        require((type == TransactionType.TRANSFER) == (destinationAccountId != null || destinationCardId != null)) {
            "only transfers have a destination"
        }
        require(destinationAccountId == null || destinationCardId == null) { "a transfer goes to one account or one card" }
        require(destinationCardId == null || invoiceMonth != null) { "an invoice payment needs its invoiceMonth" }
    }
}
