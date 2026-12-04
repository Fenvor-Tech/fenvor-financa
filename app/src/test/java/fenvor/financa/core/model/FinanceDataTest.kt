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

        val loose = data.copy(transactions = data.transactions + Transaction(99, "Sem nada", 1_000, TransactionType.EXPENSE, LocalDate.of(2026, 12, 3), null, data.accounts.first().id, null))
        assertEquals(CategorySpending.Uncategorized, CategorySpending.of(loose, YearMonth.of(2026, 12)).last().category)
        assertEquals(loose.totals(YearMonth.of(2026, 12)).second, ReportsUiState.from(loose, YearMonth.of(2026, 12)).totalExpenseCents)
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

    @Test
    fun `forecast takes what is still due this month out of the shown balance`() {
        val month = YearMonth.of(2026, 12)
        val pay = Commitment(10, CommitmentKind.FIXED, TransactionType.INCOME, "Salário", "empresa", 500_000, 5, salary.id, 1, null, month)
        val netflix = Commitment(11, CommitmentKind.FIXED, TransactionType.EXPENSE, "Netflix", "netflix", 5_590, 20, food.id, 1, null, month)
        val spotify = Commitment(12, CommitmentKind.FIXED, TransactionType.EXPENSE, "Spotify", "spotify", 2_190, 8, food.id, null, card.id, month)
        val withFixed = data.copy(
            // December's salary already came in.
            transactions = data.transactions.map { if (it.id == 1L) it.copy(commitmentId = pay.id) else it },
            commitments = listOf(pay, netflix, spotify),
        )
        assertEquals(listOf(netflix, spotify), withFixed.pendingFixed(month))
        // 4300 shown - 990 unpaid - 100 December invoice (due on the 17th) - 55,90 Netflix - 21,90 Spotify on that invoice
        assertEquals(313_220, withFixed.forecastEndOfMonth(today))
    }

    @Test
    fun `an invoice payment lowers what is owed and the limit taken, never counted twice`() {
        val december = YearMonth.of(2026, 12)
        val payment = Transaction(
            20, "Fatura", 6_000, TransactionType.TRANSFER, today, null, accountId = 1, cardId = null,
            destinationCardId = card.id, invoiceMonth = december,
        )
        val paid = data.copy(transactions = data.transactions + payment)
        assertEquals(10_000, data.invoiceDue(card, december))
        assertEquals(4_000, paid.invoiceDue(card, december))
        // December (due on the 17th) and January's future invoice.
        assertEquals(30_000, data.cardUsed(card, today))
        assertEquals(24_000, paid.cardUsed(card, today))
        // Once December is past due it counts as paid.
        assertEquals(20_000, data.cardUsed(card, LocalDate.of(2026, 12, 18)))
        // Paying moves money from the balance to the invoice: the forecast and the month's spending stay the same.
        assertEquals(321_000, data.forecastEndOfMonth(today))
        assertEquals(321_000, paid.forecastEndOfMonth(today))
        assertEquals(data.totals(december), paid.totals(december))
    }

    @Test
    fun `an archived account leaves the total, the forecast and Home, but keeps its history`() {
        val archived = data.copy(accounts = listOf(checking.copy(archived = true), savings), cards = listOf(card.copy(archived = true)))
        val home = HomeUiState.from(archived, today, hour = 9)
        assertEquals(listOf(savings.id), home.accounts.map { it.account.id })
        assertTrue(home.cards.isEmpty())
        assertEquals(0, home.totalBalanceCents)
        assertEquals(0, archived.forecastEndOfMonth(today))
        assertEquals("Corrente", archived.account(1)?.name) // still named in old transactions
    }
}
