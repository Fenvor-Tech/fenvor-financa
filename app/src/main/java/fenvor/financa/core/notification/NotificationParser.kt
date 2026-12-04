package fenvor.financa.core.notification

import fenvor.financa.core.model.PaymentMethod
import fenvor.financa.core.model.TransactionType
import java.text.Normalizer

/**
 * Words that decide what a bank notification is. Matching ignores case and accents and looks at
 * word starts, so "aprovad" matches "aprovada" and "aprovado".
 */
data class NotificationRules(
    /** At least one must appear: "compra", "pix"… */
    val transactionWords: List<String>,
    /** Any of them discards the notification: "boleto disponível", "recusada"… */
    val ignoreWords: List<String>,
    /** Any of them makes it an income: "recebido", "estorno"… */
    val incomeWords: List<String>,
) {
    companion object {
        val Default = NotificationRules(
            transactionWords = listOf(
                "compra", "pix", "pagamento", "pago", "transferência", "débito", "saque", "depósito",
                "recebeu", "recebido", "recebida", "enviado", "enviada", "estorno", "TED",
            ),
            ignoreWords = listOf(
                "boleto disponível", "disponível para pagamento", "fatura fechou", "fatura fechada",
                "fatura disponível", "vence", "vencimento", "lembrete", "agendad", "recusad", "negad",
                "não autorizad", "cancelad", "limite disponível", "aumento de limite", "pré-aprovado",
                "oferta", "cashback", "código", "token", "empréstimo",
            ),
            incomeWords = listOf(
                "recebeu", "recebido", "recebida", "depósito", "estorno", "estornad", "reembolso", "salário",
                "creditad",
            ),
        )
    }
}

/** What a notification says happened. [digitGroups] are the 4-digit numbers in it (a card's final). */
data class ParsedNotification(
    val amountCents: Long,
    val type: TransactionType,
    val description: String?,
    val digitGroups: List<String>,
    /** Pix, TED, débito, crédito, saque or boleto, when the text says so. */
    val method: PaymentMethod? = null,
    /**
     * "Pagamento da fatura": an expense that pays a card's invoice, not a new purchase.
     * shortcut: "pagamento da fatura com vencimento…" is dropped by the ignore word "vencimento"; make
     * ignore words skip payments if a bank writes it that way.
     */
    val paysInvoice: Boolean = false,
)

object NotificationParser {
    /** "R$ 1.234,56", "R$25,90", "R$ 7" */
    private val amount = Regex("""R\$\s*(\d{1,3}(?:\.\d{3})+|\d+)(?:,(\d{2}))?""")
    private val digitGroup = Regex("""(?<!\d)\d{4}(?!\d)""")

    /** Who or where, as banks write it: "em PADARIA X", "para FULANO", "de FULANO". */
    private val counterpart = Regex("""\b(?:em|no|na|para|de)\s+(?!R\$)([\p{L}\d*][^.,;!\n]{1,40})""")

    /** Words that end a name: "PADARIA X para o cartão", "MARIA no valor de". */
    private val nameEnd = Regex("""\s+(?:para|no|na|em|com|via|às|as|hoje|foi|realizad|aprovad)\b""", RegexOption.IGNORE_CASE)

    /**
     * Reads a notification's [title] and [text]. Null when it isn't a transaction: no amount, no
     * transaction word, or an ignore word.
     */
    fun parse(title: String, text: String, rules: NotificationRules): ParsedNotification? {
        val full = "$title\n$text"
        val key = full.searchKey()
        if (rules.ignoreWords.any { key.hasWord(it) }) return null
        if (rules.transactionWords.none { key.hasWord(it) }) return null
        val match = amount.find(full) ?: return null
        val cents = match.groupValues[1].replace(".", "").toLong() * 100 + (match.groupValues[2].toLongOrNull() ?: 0)
        if (cents <= 0) return null
        val type = if (rules.incomeWords.any { key.hasWord(it) }) TransactionType.INCOME else TransactionType.EXPENSE
        return ParsedNotification(
            amountCents = cents,
            type = type,
            // The name after the amount ("R$ 30,00 para Maria"), else anywhere in the text or title.
            description = amount.find(text)?.let { describe(text, it.range.last) }
                ?: describe(text, -1)
                ?: describe(title, -1)
                ?: title.trim().ifEmpty { null },
            digitGroups = digitGroup.findAll(full.replace(match.value, "")).map { it.value }.toList(),
            method = methodOf(key, type),
            paysInvoice = key.hasWord("fatura") && type == TransactionType.EXPENSE,
        )
    }

    /**
     * How the money moved, from the words in [key]. The specific ones win: "Pix no débito" is a Pix.
     * "Crédito" means the card only on an expense; on an income it is "crédito em conta".
     */
    private fun methodOf(key: String, type: TransactionType): PaymentMethod? = when {
        key.hasWord("pix") -> PaymentMethod.PIX
        key.hasWord("ted") || key.hasWord("transf") -> PaymentMethod.TRANSFER
        key.hasWord("saque") -> PaymentMethod.WITHDRAWAL
        key.hasWord("boleto") -> PaymentMethod.BOLETO
        key.hasWord("debito") -> PaymentMethod.DEBIT
        type == TransactionType.EXPENSE && key.hasWord("credito") -> PaymentMethod.CREDIT
        else -> null
    }

    /** The counterpart named after the amount (or anywhere when [after] is -1), tidied up. */
    private fun describe(text: String, after: Int): String? {
        val from = if (after in text.indices) after + 1 else 0
        val found = counterpart.find(text, from.coerceAtMost(text.length))?.groupValues?.get(1) ?: return null
        val name = found.trim().split(nameEnd).first().trim()
        if (name.length < 2 || name.any(Char::isDigit) && name.none(Char::isLetter)) return null
        return name.toTitle()
    }

    private fun String.toTitle(): String =
        if (any(Char::isLowerCase)) this else lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar(Char::titlecase) }
}

/** Whether [word] (any case or accents) starts a word of this [searchKey] text: "aprovad" finds "aprovada". */
fun String.hasWord(word: String): Boolean {
    val w = word.searchKey().trim()
    if (w.isEmpty()) return false
    var i = indexOf(w)
    while (i >= 0) {
        if (i == 0 || !this[i - 1].isLetterOrDigit()) return true
        i = indexOf(w, i + 1)
    }
    return false
}

/** Lowercase without accents, for matching typed words against notification text. */
fun String.searchKey(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "")
