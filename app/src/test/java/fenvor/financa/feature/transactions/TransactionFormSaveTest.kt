package fenvor.financa.feature.transactions

import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.Institution
import fenvor.financa.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class TransactionFormSaveTest {
    private val card = CreditCard(3, "Roxinho", Institution.NUBANK, null, 500_000, closingDay = 10, dueDay = 17, paymentAccountId = null, color = 0)

    @Test
    fun `card purchase in installments splits the total one invoice apart`() {
        val form = TransactionFormUiState(
            type = TransactionType.EXPENSE,
            amountCents = 10_000,
            categoryId = 1,
            source = MoneySource.OfCard(3),
            date = LocalDate.of(2026, 12, 3),
            installments = 3,
            cards = listOf(card),
        )
        val saved = form.toTransactions(groupId = 99)
        assertEquals(listOf(3_334L, 3_333L, 3_333L), saved.map { it.amountCents })
        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2027, 1), YearMonth.of(2027, 2)), saved.map { it.invoiceMonth })
        assertEquals(listOf(1, 2, 3), saved.map { it.installment!!.number })
        assertEquals(setOf(99L), saved.map { it.installment!!.groupId }.toSet())
    }

    @Test
    fun `account expense is a single transaction without invoice`() {
        val form = TransactionFormUiState(
            amountCents = 2_500,
            description = "  Mercado ",
            categoryId = 1,
            source = MoneySource.OfAccount(5),
            date = LocalDate.of(2026, 12, 3),
        )
        val saved = form.toTransactions(groupId = 1).single()
        assertEquals("Mercado", saved.description)
        assertEquals(5L, saved.accountId)
        assertEquals(null, saved.invoiceMonth)
    }
}
