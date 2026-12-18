package com.phi.nance.domain.model

import com.phi.nance.domain.model.AmountInput.Result.Invalid
import com.phi.nance.domain.model.AmountInput.Result.Valid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountInputTest {

    @Test
    fun `plain amounts are accepted`() {
        assertEquals(Valid(120.0), AmountInput.parse("120"))
        assertEquals(Valid(12.5), AmountInput.parse(" 12.50 "))
        assertEquals(Valid(0.01), AmountInput.parse("0.01"))
        // Half-typed forms the old toDoubleOrNull() check also accepted
        assertEquals(Valid(12.0), AmountInput.parse("12."))
        assertEquals(Valid(0.5), AmountInput.parse(".5"))
    }

    @Test
    fun `the limit itself is accepted, one paisa more is not`() {
        assertEquals(Valid(9_999_999.0), AmountInput.parse("9999999"))
        assertTrue(AmountInput.parse("9999999.01") is Invalid)
        assertTrue(AmountInput.parse("99999999999999999999") is Invalid)
    }

    @Test
    fun `text Double parsing would accept is rejected`() {
        for (text in listOf("NaN", "Infinity", "-Infinity", "1e9", "0x10", "1,000", "12.5.6", ".", "abc", "", "  ")) {
            assertTrue("\"$text\" should be invalid", AmountInput.parse(text) is Invalid)
        }
    }

    @Test
    fun `zero and negative amounts are rejected`() {
        assertEquals(Invalid("Amount must be more than 0"), AmountInput.parse("0"))
        assertEquals(Invalid("Amount must be more than 0"), AmountInput.parse("0.00"))
        assertTrue(AmountInput.parse("-5") is Invalid)
    }

    @Test
    fun `zero is accepted where it means not set`() {
        assertEquals(Valid(0.0), AmountInput.parse("0", allowZero = true))
    }

    @Test
    fun `more than 2 decimal places is rejected`() {
        assertEquals(Invalid("Amounts can have at most 2 decimal places"), AmountInput.parse("1.005"))
        assertEquals(Valid(1.5), AmountInput.parse("1.500"))
    }

    @Test
    fun `limits and balances use the larger maximum`() {
        assertEquals(Valid(50_000_000.0), AmountInput.parseOptional("50000000"))
        assertEquals(Valid(999_999_999_999.0), AmountInput.parseOptional("999999999999"))
        assertTrue(AmountInput.parseOptional("1000000000000") is Invalid)
    }

    @Test
    fun `optional fields treat blank and 0 as not set but still reject junk`() {
        assertEquals(Valid(0.0), AmountInput.parseOptional(""))
        assertEquals(Valid(0.0), AmountInput.parseOptional("0"))
        assertTrue(AmountInput.parseOptional("NaN") is Invalid)
        assertTrue(AmountInput.parseOptional("1e20") is Invalid)
    }
}
