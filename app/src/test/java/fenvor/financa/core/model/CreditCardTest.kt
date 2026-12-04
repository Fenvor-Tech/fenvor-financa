package fenvor.financa.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CreditCardTest {
    private fun card(closing: Int, due: Int, lastFour: String? = "4821") = CreditCard(
        id = 1, nickname = "Teste", issuer = Institution.NUBANK, lastFourDigits = lastFour,
        limitCents = 100_000, closingDay = closing, dueDay = due, paymentAccountId = null, color = 0,
    )

    @Test
    fun `purchase before the closing day goes to this month's invoice`() {
        assertEquals(YearMonth.of(2026, 12), card(10, 17).invoiceMonthFor(LocalDate.of(2026, 12, 9)))
    }

    @Test
    fun `purchase on or after the closing day goes to the next invoice`() {
        assertEquals(YearMonth.of(2027, 1), card(10, 17).invoiceMonthFor(LocalDate.of(2026, 12, 10)))
        assertEquals(YearMonth.of(2027, 1), card(10, 17).invoiceMonthFor(LocalDate.of(2026, 12, 31)))
    }

    @Test
    fun `closing day past the end of a short month closes on its last day`() {
        assertEquals(YearMonth.of(2027, 2), card(31, 8).invoiceMonthFor(LocalDate.of(2027, 2, 27)))
        assertEquals(YearMonth.of(2027, 3), card(31, 8).invoiceMonthFor(LocalDate.of(2027, 2, 28)))
    }

    @Test
    fun `due date falls after closing, moving to the next month when needed`() {
        assertEquals(LocalDate.of(2026, 12, 17), card(10, 17).dueDateOf(YearMonth.of(2026, 12)))
        assertEquals(LocalDate.of(2027, 1, 5), card(25, 5).dueDateOf(YearMonth.of(2026, 12)))
        assertEquals(LocalDate.of(2027, 2, 28), card(31, 31).dueDateOf(YearMonth.of(2027, 1)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects anything but exactly four digits`() {
        card(10, 17, lastFour = "48211")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a transaction cannot use both an account and a card`() {
        Transaction(1, "x", 100, TransactionType.EXPENSE, LocalDate.of(2026, 12, 1), 1, accountId = 1, cardId = 1, invoiceMonth = YearMonth.of(2026, 12))
    }
}
