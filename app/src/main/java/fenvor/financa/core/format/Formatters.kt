package fenvor.financa.core.format

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")

object Money {
    /** Most digits the amount inputs accept: R$ 999.999.999,99. */
    const val MAX_INPUT_DIGITS = 11

    /**
     * "R$ 1.234,56". With [signed], positive values get "+" and negative ones "−".
     * Written by hand instead of NumberFormat so the output doesn't depend on the device's
     * locale data (some versions insert non-breaking spaces).
     */
    fun format(cents: Long, signed: Boolean = false): String {
        val negative = cents < 0
        val abs = if (negative) -cents else cents
        val reais = abs / 100
        val centavos = (abs % 100).toInt()
        val grouped = reais.toString().reversed().chunked(3).joinToString(".").reversed()
        val sign = when {
            negative -> "−"
            signed && cents > 0 -> "+"
            else -> ""
        }
        return "${sign}R$ $grouped,${centavos.toString().padStart(2, '0')}"
    }

    /** Turns whatever was typed into cents, keeping only digits ("1.234,5x6" -> 123456). */
    fun centsFromDigits(text: String): Long =
        text.filter(Char::isDigit).trimStart('0').take(MAX_INPUT_DIGITS).ifEmpty { "0" }.toLong()
}

object Dates {
    private val dayHeader = DateTimeFormatter.ofPattern("EEE, dd MMM", PtBr)
    private val shortDate = DateTimeFormatter.ofPattern("dd/MM/yyyy", PtBr)
    private val dayMonth = DateTimeFormatter.ofPattern("dd/MM", PtBr)

    /** "Dezembro 2026" */
    fun monthYearTitle(month: YearMonth): String =
        "${month.month.getDisplayName(TextStyle.FULL, PtBr).replaceFirstChar { it.titlecase(PtBr) }} ${month.year}"

    /** "DEZ" */
    fun monthShort(month: YearMonth): String =
        month.month.getDisplayName(TextStyle.SHORT, PtBr).trimEnd('.').uppercase(PtBr)

    /** "QUA, 02 DEZ" */
    fun dayHeader(date: LocalDate): String = dayHeader.format(date).replace(".", "").uppercase(PtBr)

    /** "02/12" */
    fun dayMonth(date: LocalDate): String = dayMonth.format(date)

    /** "02/12/2026" */
    fun short(date: LocalDate): String = shortDate.format(date)
}
