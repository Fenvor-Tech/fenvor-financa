package fenvor.financa.core.model

import fenvor.financa.feature.home.HomeUiState
import fenvor.financa.feature.reports.CategorySpending
import fenvor.financa.feature.reports.ReportsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FinanceDataTest {
    private val today = LocalDate.of(2026, 12, 15)
    private val checking = Account(1, "Corrente", Institution.NUBANK, 100_000)
    private val savings = Account(2, "Reserva", Institution.GENERIC, 0, hideBalance = true)
    private val card = CreditCard(1, "Cartão", Institution.NUBANK, null, 500_000, closingDay = 10, dueDay = 17, paymentAccountId = 1, color = 0)
    private val food = Category(1, "Alimentação", CategoryIcon.FOOD, 0xFFE8821E, TransactionType.EXPENSE)
    private val market = Category(2, "Mercado", CategoryIcon.GROCERIES, 0xFFF5A623, TransactionType.EXPENSE)
    private val salary = Category(3, "Salário", CategoryIcon.SALARY, 0xFF12A05F, TransactionType.INCOME)

    private fun onCard(id: Long, cents: Long, date: LocalDate, category: Category) = Transaction(
        id, "Compra $id", cents, TransactionType.EXPENSE, date, category.id, accountId = null, cardId = card.id,
        invoiceMonth = card.invoiceMonthFor(date),
    )

    private val data = FinanceData(
        accounts = listOf(checking, savings),
        cards = listOf(card),
        categories = listOf(food, market, salary),
        transactions = listOf(
            Transaction(1, "Salário", 500_000, TransactionType.INCOME, LocalDate.of(2026, 12, 5), salary.id, accountId = 1, cardId = null),
            Transaction(2, "Aluguel", 150_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 6), market.id, accountId = 1, cardId = null),
            Transaction(3, "Reserva", 50_000, TransactionType.TRANSFER, LocalDate.of(2026, 12, 7), null, accountId = 1, cardId = null, destinationAccountId = 2),
            Transaction(4, "Futuro", 99_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 28), food.id, accountId = 1, cardId = null, paid = false),
            onCard(5, 10_000, LocalDate.of(2026, 12, 9), food), // closes in December
            onCard(6, 20_000, LocalDate.of(2026, 12, 12), food), // after closing: January invoice
            Transaction(7, "Novembro", 30_000, TransactionType.INCOME, LocalDate.of(2026, 11, 20), salary.id, accountId = 1, cardId = null),
        ),
    )

    @Test
    fun `balance counts only paid money in and out of the account`() {
        // 1000 + 5000 (salary) - 1500 (rent) - 500 (to savings) + 300 (November); the unpaid 990 is ignored
        assertEquals(430_000, data.balanceOf(checking))
        assertEquals(50_000, data.balanceOf(savings))
    }

    @Test
    fun `invoice sums only the purchases of that invoice`() {
        assertEquals(10_000, data.invoiceTotal(card, YearMonth.of(2026, 12)))
        assertEquals(20_000, data.invoiceTotal(card, YearMonth.of(2027, 1)))
    }

    @Test
    fun `month totals ignore transfers`() {
        assertEquals(500_000L to 279_000L, data.totals(YearMonth.of(2026, 12)))
    }

    @Test
    fun `spending is grouped by category, biggest first, fractions add up to one`() {
        val spending = CategorySpending.of(data, YearMonth.of(2026, 12))
        assertEquals(listOf(market, food), spending.map { it.category })
        assertEquals(listOf(150_000L, 129_000L), spending.map { it.cents })
        assertEquals(1f, spending.sumOf { it.fraction.toDouble() }.toFloat(), 0.0001f)
    }

    @Test
    fun `reports show the selected month and the five before it, from real data only`() {
        val reports = ReportsUiState.from(data, YearMonth.of(2026, 12))
        assertEquals(6, reports.months.size)
        assertEquals(30_000, reports.months[4].incomeCents) // November
        assertEquals(500_000, reports.months[5].incomeCents) // December
        assertEquals(0, reports.months[0].incomeCents + reports.months[0].expenseCents)
        assertFalse(ReportsUiState.from(FinanceData.Empty, YearMonth.of(2026, 12)).hasHistory)
    }

    @Test
    fun `home starts empty and leaves accounts outside the total`() {
        val empty = HomeUiState.from(FinanceData.Empty, today, hour = 9)
        assertTrue(empty.accounts.isEmpty() && empty.cards.isEmpty())
        assertTrue(FinanceData.Empty.categories.isEmpty()) // no built-in categories
        assertEquals(0, empty.totalBalanceCents)
        assertEquals("Bom dia", empty.greeting)

        val home = HomeUiState.from(data, today, hour = 20)
        assertEquals(2, home.accounts.size)
        assertEquals(430_000, home.totalBalanceCents) // savings is outside the total
        assertEquals("Boa noite", home.greeting)
    }
}
