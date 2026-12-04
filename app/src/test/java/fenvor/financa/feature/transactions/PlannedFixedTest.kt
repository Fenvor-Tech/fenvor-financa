package fenvor.financa.feature.transactions

import fenvor.financa.core.model.Account
import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Institution
import fenvor.financa.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PlannedFixedTest {
    private val today = LocalDate.of(2026, 12, 4)
    private val december = YearMonth.of(2026, 12)
    private val netflix = Commitment(5, CommitmentKind.FIXED, TransactionType.EXPENSE, "Netflix", "netflix", 5_590, 20, null, 1, null, december)
    private val data = FinanceData(listOf(Account(1, "Nubank", Institution.NUBANK, 0)), emptyList(), emptyList(), emptyList(), listOf(netflix))

    private fun planned(d: FinanceData, month: YearMonth) =
        TransactionsUiState.from(d, month, TransactionFilter.ALL, today).days.flatMap { it.items }.filter { it.fixedId != null }

    @Test
    fun `a fixed item shows as planned this month and the next ones, until it is registered`() {
        val dec = planned(data, december).single()
        assertEquals(LocalDate.of(2026, 12, 20), dec.date)
        assertEquals(1, planned(data, december.plusMonths(3)).size)
        assertTrue(planned(data, december.minusMonths(1)).isEmpty()) // the past only shows what happened
        assertEquals(5_590, TransactionsUiState.from(data, december, TransactionFilter.ALL, today).expenseCents)

        // Tapping it registers this month's occurrence, linked to the fixed item.
        val form = TransactionFormUiState.forFixed(data, netflix.id, dec.date, today)
        assertTrue(form.canSave && !form.allowsRepeat)
        val saved = form.toSave(groupId = 1).transactions.single()
        assertEquals(netflix.id, saved.commitmentId)
        assertTrue(planned(data.copy(transactions = listOf(saved.copy(id = 9))), december).isEmpty())
    }
}
