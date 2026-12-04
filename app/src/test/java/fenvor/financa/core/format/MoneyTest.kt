package fenvor.financa.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {
    @Test
    fun `formats reais with thousands separators and two decimals`() {
        assertEquals("R$ 0,00", Money.format(0))
        assertEquals("R$ 0,05", Money.format(5))
        assertEquals("R$ 12,30", Money.format(1230))
        assertEquals("R$ 1.234,56", Money.format(123456))
        assertEquals("R$ 999.999.999,99", Money.format(99_999_999_999))
    }

    @Test
    fun `signs only when asked, minus always`() {
        assertEquals("+R$ 10,00", Money.format(1000, signed = true))
        assertEquals("−R$ 10,00", Money.format(-1000))
        assertEquals("−R$ 10,00", Money.format(-1000, signed = true))
        assertEquals("R$ 0,00", Money.format(0, signed = true))
    }

    @Test
    fun `keypad pushes digits in from the right and caps the length`() {
        var cents = 0L
        for (d in listOf(4, 1, 2, 3, 7)) cents = Money.appendDigit(cents, d)
        assertEquals(41237, cents)
        assertEquals(4123, Money.dropDigit(cents))

        val max = 99_999_999_999L
        assertEquals(max, Money.appendDigit(max, 9))
    }

    @Test
    fun `parses only the digits of typed text`() {
        assertEquals(123456, Money.centsFromDigits("R$ 1.234,56"))
        assertEquals(1234567, Money.centsFromDigits("R$ 1.234,567"))
        assertEquals(0, Money.centsFromDigits(""))
        assertEquals(0, Money.centsFromDigits("R$ 0,00"))
        assertEquals(99_999_999_999, Money.centsFromDigits("9".repeat(20)))
    }
}
