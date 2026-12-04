package fenvor.financa.feature.transactions

import fenvor.financa.core.model.Account
import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Institution
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionType
import fenvor.financa.core.notification.linkFixed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun `a salary that came in without its keyword is linked, or offered to link`() {
        val month = december
        val salary = Commitment(6, CommitmentKind.FIXED, TransactionType.INCOME, "Salário", "salario", 500_000, 5, null, 1, null, month)
        val withSalary = data.copy(commitments = listOf(netflix, salary))
        // The bank wrote "Você recebeu R$ 5.010,00 de EMPRESA XYZ": no keyword, 0,2% more, one day late.
        val received = Transaction(0, "Empresa Xyz", 501_000, TransactionType.INCOME, LocalDate.of(2026, 12, 6), null, 1, null)
        val linked = withSalary.linkFixed(received, itemDescription = true)
        assertEquals(salary.id, linked.commitmentId)
        assertEquals("Salário", linked.description)
        // Too far from the amount or the day, or on another account: left alone.
        assertNull(withSalary.linkFixed(received.copy(amountCents = 300_000)).commitmentId)
        assertNull(withSalary.linkFixed(received.copy(date = LocalDate.of(2026, 12, 20))).commitmentId)
        assertNull(withSalary.linkFixed(received.copy(accountId = 2)).commitmentId)

        // Saved unlinked (say, 20% less), the planned salary offers it under "Já caiu?".
        val loose = withSalary.copy(transactions = listOf(received.copy(id = 7, amountCents = 400_000)))
        val state = TransactionsUiState.from(loose, month, TransactionFilter.ALL, today)
        assertEquals(listOf(7L), state.candidates[salary.id]?.map { it.id })
        // Linking it ends the planned row.
        val done = loose.copy(transactions = loose.transactions.map { it.copy(commitmentId = salary.id) })
        assertTrue(planned(done, month).none { it.fixedId == salary.id })
    }
}
