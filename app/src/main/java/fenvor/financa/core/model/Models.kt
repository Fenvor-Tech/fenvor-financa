package fenvor.financa.core.model

import java.time.LocalDate
import java.time.YearMonth

/*
 * Pure domain models. Amounts are always Long cents (never Double) and always positive:
 * the direction comes from TransactionType. Colors are stored as ARGB Longs.
 * Phase 2 maps the Room entities to these.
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

data class Installment(val number: Int, val total: Int, val groupId: Long)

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
    val paid: Boolean = true,
    /** Fixed when the purchase is recorded, so changing the card's closing day never moves old purchases. */
    val invoiceMonth: YearMonth? = null,
    val installment: Installment? = null,
    val notes: String? = null,
    val source: TransactionSource = TransactionSource.MANUAL,
) {
    init {
        require(amountCents > 0) { "amountCents must be positive" }
        require((accountId == null) != (cardId == null)) { "a transaction uses exactly one account or one card" }
        require(cardId == null || invoiceMonth != null) { "card purchases need an invoiceMonth" }
        require((type == TransactionType.TRANSFER) == (destinationAccountId != null)) {
            "only transfers have a destination account"
        }
    }
}
