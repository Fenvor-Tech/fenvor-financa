package fenvor.financa.feature.transactions

import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.Institution
import fenvor.financa.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
            repeat = Repeat.INSTALLMENTS,
            installments = 3,
            cards = listOf(card),
        )
        val save = form.toSave(groupId = 99)
        assertEquals(CommitmentKind.PURCHASE, save.commitment!!.kind)
        val saved = save.transactions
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
        val save = form.toSave(groupId = 1)
        assertNull(save.commitment)
        val saved = save.transactions.single()
        assertEquals("Mercado", saved.description)
        assertEquals(5L, saved.accountId)
        assertEquals(null, saved.invoiceMonth)
    }

    @Test
    fun `financing saves only the installments left, monthly from the next one`() {
        val form = TransactionFormUiState(
            amountCents = 120_000, // each installment
            description = "Carro",
            categoryId = 1,
            source = MoneySource.OfAccount(5),
            date = LocalDate.of(2026, 12, 5),
            paid = false,
            repeat = Repeat.INSTALLMENTS,
            planKind = CommitmentKind.FINANCING,
            installments = 48,
            paidBefore = 10,
            anticipated = 2,
        )
        val save = form.toSave(groupId = 7)
        val plan = save.commitment!!
        assertEquals(CommitmentKind.FINANCING, plan.kind)
        assertEquals(120_000L, plan.amountCents)
        assertEquals("Carro", plan.keyword) // the description when left empty
        assertEquals((11..46).toList(), save.transactions.map { it.installment!!.number })
        assertTrue(save.transactions.all { it.amountCents == 120_000L && !it.paid })
        assertEquals(LocalDate.of(2027, 1, 5), save.transactions[1].date)
    }

    @Test
    fun `a fixed expense saves this month's transaction only when already paid`() {
        val form = TransactionFormUiState(
            amountCents = 5_590,
            description = "Netflix",
            categoryId = 1,
            source = MoneySource.OfAccount(5),
            date = LocalDate.of(2026, 12, 10),
            repeat = Repeat.MONTHLY,
            keyword = " netflix.com ",
            paid = false,
        )
        val pending = form.toSave(groupId = 1)
        assertEquals(CommitmentKind.FIXED, pending.commitment!!.kind)
        assertEquals("netflix.com", pending.commitment.keyword)
        assertEquals(10, pending.commitment.dayOfMonth)
        assertTrue(pending.transactions.isEmpty())
        assertEquals(1, form.copy(paid = true).toSave(groupId = 1).transactions.size)
    }

    @Test
    fun `a transfer to a card pays its last closed invoice`() {
        val form = TransactionFormUiState(
            type = TransactionType.TRANSFER,
            amountCents = 5_000,
            source = MoneySource.OfAccount(1),
            destination = MoneySource.OfCard(3),
            date = LocalDate.of(2026, 12, 12),
            cards = listOf(card),
        )
        val t = form.toSave(groupId = 1).transactions.single()
        assertEquals(3L, t.destinationCardId)
        assertNull(t.destinationAccountId)
        assertNull(t.cardId)
        assertEquals(YearMonth.of(2026, 12), t.invoiceMonth) // closed on the 10th
    }
}
