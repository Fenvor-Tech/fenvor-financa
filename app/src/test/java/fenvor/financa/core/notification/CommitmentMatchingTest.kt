package fenvor.financa.core.notification

import fenvor.financa.core.model.Account
import fenvor.financa.core.model.Commitment
import fenvor.financa.core.model.CommitmentKind
import fenvor.financa.core.model.FinanceData
import fenvor.financa.core.model.Installment
import fenvor.financa.core.model.Institution
import fenvor.financa.core.model.Transaction
import fenvor.financa.core.model.TransactionSource
import fenvor.financa.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CommitmentMatchingTest {
    private val december = YearMonth.of(2026, 12)
    private val netflix = Commitment(1, CommitmentKind.FIXED, TransactionType.EXPENSE, "Netflix", "netflix", 5_590, 10, 4, 1, null, december)
    private val car = Commitment(
        2, CommitmentKind.FINANCING, TransactionType.EXPENSE, "Carro", "banco auto", 120_000, 5, null, 1, null, december,
        totalInstallments = 48, paidBefore = 10,
    )

    private fun carInstallment(id: Long, number: Int, date: LocalDate) = Transaction(
        id, "Carro", 120_000, TransactionType.EXPENSE, date, null, accountId = 1, cardId = null, paid = false,
        installment = Installment(number, 48, 7), commitmentId = car.id,
    )

    private val data = FinanceData(
        accounts = listOf(Account(1, "Corrente", Institution.NUBANK, 0)),
        cards = emptyList(),
        categories = emptyList(),
        transactions = listOf(carInstallment(21, 12, LocalDate.of(2027, 1, 5)), carInstallment(20, 11, LocalDate.of(2026, 12, 5))),
        commitments = listOf(netflix, car),
    )

    private fun parsed(cents: Long, type: TransactionType = TransactionType.EXPENSE) =
        ParsedNotification(cents, type, description = null, digitGroups = emptyList())

    private val dec12 = LocalDate.of(2026, 12, 12)

    @Test
    fun `a fixed expense is booked with its category and account when keyword and amount fit`() {
        val t = data.bookCommitment(parsed(5_990), "Compra aprovada\nNETFLIX.COM R$ 59,90", dec12)!!
        assertEquals(netflix.id, t.commitmentId)
        assertEquals(4L, t.categoryId)
        assertEquals(1L, t.accountId)
        assertEquals(5_990L, t.amountCents) // what was actually charged
        assertEquals(TransactionSource.NOTIFICATION, t.source)
    }

    @Test
    fun `no match when already booked this month, far off in amount, or of the other type`() {
        val booked = data.copy(
            transactions = data.transactions + Transaction(
                30, "Netflix", 5_590, TransactionType.EXPENSE, LocalDate.of(2026, 12, 3), 4, 1, null, commitmentId = netflix.id,
            ),
        )
        assertNull(booked.bookCommitment(parsed(5_590), "Netflix R$ 55,90", dec12))
        assertNull(data.bookCommitment(parsed(20_000), "Netflix R$ 200,00", dec12))
        assertNull(data.bookCommitment(parsed(5_590, TransactionType.INCOME), "Netflix R$ 55,90", dec12))
        assertNull(data.bookCommitment(parsed(5_590), "Spotify R$ 55,90", dec12))
    }

    @Test
    fun `an installment payment marks the earliest unpaid installment as paid`() {
        val t = data.bookCommitment(parsed(120_000), "Débito automático\nBANCO AUTO R$ 1.200,00", LocalDate.of(2026, 12, 6))!!
        assertEquals(20L, t.id)
        assertTrue(t.paid)
        assertEquals(LocalDate.of(2026, 12, 6), t.date)
        assertEquals(11, t.installment!!.number)
    }
}
