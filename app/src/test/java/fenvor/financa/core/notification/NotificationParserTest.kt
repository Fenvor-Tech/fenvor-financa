package fenvor.financa.core.notification

import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.Institution
import fenvor.financa.core.model.PaymentMethod
import fenvor.financa.core.model.TransactionSource
import fenvor.financa.core.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class NotificationParserTest {
    private val rules = NotificationRules.Default
    private fun parse(title: String, text: String) = NotificationParser.parse(title, text, rules)

    @Test
    fun `card purchase gives amount, merchant and final digits`() {
        val p = parse("Compra aprovada", "Compra de R$ 1.234,56 APROVADA em PADARIA PAO QUENTE para o cartão com final 4821.")
        assertNotNull(p)
        assertEquals(123_456L, p!!.amountCents)
        assertEquals(TransactionType.EXPENSE, p.type)
        assertEquals("Padaria Pao Quente", p.description)
        assertTrue("4821" in p.digitGroups)
    }

    @Test
    fun `pix sent is an expense to the person`() {
        val p = parse("Pix enviado", "Você enviou um Pix de R$ 30,00 para Maria Souza.")!!
        assertEquals(3_000L, p.amountCents)
        assertEquals(TransactionType.EXPENSE, p.type)
        assertEquals("Maria Souza", p.description)
    }

    @Test
    fun `pix received is an income`() {
        val p = parse("Pix recebido", "Você recebeu um Pix de R$ 100,00 de JOAO DA SILVA.")!!
        assertEquals(TransactionType.INCOME, p.type)
        assertEquals("Joao Da Silva", p.description)
    }

    @Test
    fun `amount without cents`() {
        assertEquals(700L, parse("Compra no débito", "Compra de R$ 7 em BANCA")!!.amountCents)
    }

    @Test
    fun `reminders, offers and refused purchases are ignored`() {
        assertNull(parse("Boleto disponível", "Boleto disponível de R$ 89,90 para pagamento até 10/12."))
        assertNull(parse("Sua fatura fechou", "A fatura de dezembro fechou em R$ 540,10."))
        assertNull(parse("Compra recusada", "Compra de R$ 50,00 em LOJA X foi recusada."))
        assertNull(parse("Novidade", "Você tem R$ 5.000,00 de limite pré-aprovado. Aproveite!"))
        assertNull(parse("Pix agendado", "Pix de R$ 20,00 agendado para amanhã."))
    }

    @Test
    fun `no amount or no transaction word is not a transaction`() {
        assertNull(parse("Compra aprovada", "Sua compra foi aprovada."))
        assertNull(parse("Saldo", "Seu saldo é R$ 300,00."))
    }

    @Test
    fun `matching ignores case and accents`() {
        val custom = rules.copy(ignoreWords = listOf("Promoção"))
        assertNull(NotificationParser.parse("PROMOCAO", "Compra de R$ 10,00 com desconto", custom))
    }

    private val nubankCard = CreditCard(7, "Roxinho", Institution.NUBANK, "4821", 500_000, closingDay = 1, dueDay = 8, paymentAccountId = null, color = 0)
    private val otherCard = CreditCard(8, "Outro", Institution.ITAU, "1111", 500_000, closingDay = 1, dueDay = 8, paymentAccountId = null, color = 0)
    private val day = LocalDate.of(2026, 12, 3)

    @Test
    fun `purchase naming a card's final goes to that card with its invoice`() {
        val p = parse("Compra aprovada", "Compra de R$ 25,90 em MERCADO no cartão final 1111")!!
        val t = p.toTransaction(day, accountId = 1, cardId = 7, cards = listOf(nubankCard, otherCard), fallbackDescription = "Nubank")!!
        assertEquals(8L, t.cardId)
        assertNull(t.accountId)
        assertEquals(YearMonth.of(2027, 1), t.invoiceMonth)
        assertEquals(TransactionSource.NOTIFICATION, t.source)
    }

    @Test
    fun `credit purchase goes to the app's card, the rest to its account`() {
        val credit = parse("Compra no crédito", "Compra de R$ 25,90 em MERCADO")!!
        assertEquals(7L, credit.toTransaction(day, 1, 7, listOf(nubankCard), "Nubank")!!.cardId)
        val pix = parse("Pix enviado", "Pix de R$ 25,90 enviado para Ana")!!
        assertEquals(1L, pix.toTransaction(day, 1, 7, listOf(nubankCard), "Nubank")!!.accountId)
    }

    @Test
    fun `income never goes to a card, and nothing is recorded without a place`() {
        val income = parse("Pix recebido", "Você recebeu R$ 50,00 de Ana")!!
        assertNull(income.toTransaction(day, accountId = null, cardId = 7, cards = listOf(nubankCard), fallbackDescription = "Nubank"))
        val purchase = parse("Compra aprovada", "Compra de R$ 5,00 em LOJA")!!
        assertNull(purchase.toTransaction(day, accountId = null, cardId = null, cards = emptyList(), fallbackDescription = "Nubank"))
    }

    @Test
    fun `invoice payment is a transfer from the account to the card`() {
        val p = NotificationParser.parse("Nubank", "Pagamento da fatura de R$ 1.500,00 realizado com sucesso.", rules)!!
        assertTrue(p.paysInvoice)
        val t = p.toTransaction(day, accountId = 1, cardId = 7, cards = listOf(nubankCard, otherCard), fallbackDescription = "Nubank")!!
        assertEquals(TransactionType.TRANSFER, t.type)
        assertEquals(1L, t.accountId)
        assertEquals(7L, t.destinationCardId)
        assertEquals(YearMonth.of(2026, 12), t.invoiceMonth) // closes on the 1st: paid on Dec 3, it's December's
        // A purchase is not a payment.
        assertTrue(!NotificationParser.parse("Nubank", "Compra de R$ 30,00 aprovada em PADARIA", rules)!!.paysInvoice)
    }

    @Test
    fun `tells pix, TED, debit, credit, saque and boleto apart`() {
        assertEquals(PaymentMethod.PIX, parse("Pix enviado", "Você enviou um Pix de R$ 30,00 para Maria")!!.method)
        assertEquals(PaymentMethod.PIX, parse("Pix recebido", "Você recebeu um Pix de R$ 30,00 de Maria")!!.method)
        assertEquals(PaymentMethod.TRANSFER, parse("TED enviada", "Transferência de R$ 500,00 enviada para Joao")!!.method)
        assertEquals(PaymentMethod.DEBIT, parse("Compra no débito", "Compra de R$ 7 em BANCA")!!.method)
        assertEquals(PaymentMethod.CREDIT, parse("Compra no crédito", "Compra de R$ 25,90 em MERCADO")!!.method)
        assertEquals(PaymentMethod.WITHDRAWAL, parse("Saque", "Saque de R$ 100,00 realizado")!!.method)
        assertEquals(PaymentMethod.BOLETO, parse("Pagamento", "Pagamento de boleto de R$ 80,00 realizado")!!.method)
        // "Crédito" on an income is "crédito em conta", not the card.
        assertNull(parse("Depósito", "Crédito em conta de R$ 50,00 recebido")!!.method)
    }

    @Test
    fun `a debit purchase stays in the account even with the card's final digits`() {
        val debit = parse("Compra no débito", "Compra no débito de R$ 12,00 em PADARIA com o cartão final 4821")!!
        val t = debit.toTransaction(day, accountId = 1, cardId = 7, cards = listOf(nubankCard), fallbackDescription = "Nubank")!!
        assertEquals(1L, t.accountId)
        assertNull(t.cardId)
        assertEquals(PaymentMethod.DEBIT, t.method)
        // The same text in credit goes to the card.
        val credit = parse("Compra no crédito", "Compra no crédito de R$ 12,00 em PADARIA com o cartão final 4821")!!
        assertEquals(7L, credit.toTransaction(day, 1, 7, listOf(nubankCard), "Nubank")!!.cardId)
    }

    @Test
    fun `a pix out of one account and into another is one transfer`() {
        val sent = parse("Pix enviado", "Você enviou um Pix de R$ 200,00 para Bruno")!!.toTransaction(day, 1, null, emptyList(), "Nubank")!!.copy(id = 41)
        val received = parse("Pix recebido", "Você recebeu um Pix de R$ 200,00 de Bruno")!!.toTransaction(day, 2, null, emptyList(), "Inter")!!
        val transfer = ownTransfer(sent, received)!!
        assertEquals(TransactionType.TRANSFER, transfer.type)
        assertEquals(41L, transfer.id) // replaces the half already saved
        assertEquals(1L, transfer.accountId)
        assertEquals(2L, transfer.destinationAccountId)
        // Either order works.
        assertEquals(2L, ownTransfer(received.copy(id = 42), sent.copy(id = 0))!!.destinationAccountId)
        // Different amount, same account, or a card purchase: not a move.
        assertNull(ownTransfer(sent, received.copy(amountCents = 19_999)))
        assertNull(ownTransfer(sent, received.copy(accountId = 1)))
        assertNull(ownTransfer(sent, received.copy(method = PaymentMethod.CREDIT)))
        assertTrue(isMoveHalf(sent))
    }
}
