package fenvor.financa.core.notification

import fenvor.financa.core.model.CreditCard
import fenvor.financa.core.model.Institution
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
}
