package com.phi.nance.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MoneyTest {

    @Test
    fun `adding cents has no floating point error`() {
        val sum = Money.fromDouble(0.1) + Money.fromDouble(0.2)
        assertEquals(Money(30), sum)
        assertEquals(0.3, sum.toDouble(), 0.0)
    }

    @Test
    fun `summing many small amounts stays exact`() {
        val total = List(1000) { 0.10 }.sumOfMoney { Money.fromDouble(it) }
        assertEquals(Money(10_000), total)
    }

    @Test
    fun `rounds half up from the decimal value, not the binary one`() {
        // 2.675 is stored as 2.67499999..., naive Math.round(x * 100) would give 2.67
        assertEquals(268L, Money.fromDouble(2.675).minorUnits)
        assertEquals(25050L, Money.of(BigDecimal("250.50")).minorUnits)
    }

    @Test
    fun `existing stored amounts read back unchanged`() {
        listOf(120.0, 250.5, 0.01, 99.99, 9_999_999.0).forEach { stored ->
            assertEquals(stored, Money.fromDouble(stored).toDouble(), 0.0)
        }
    }

    @Test
    fun `transaction amounts convert through the money property`() {
        val tx = Transaction(amount = 199.99, title = "Shoes", category = "shopping")
        assertEquals(Money(19_999), tx.money)
    }

    @Test
    fun `non finite values are rejected instead of becoming zero`() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { value ->
            assertThrows(IllegalArgumentException::class.java) { Money.fromDouble(value) }
        }
    }

    @Test
    fun `addition and subtraction up to the Long limits still work`() {
        assertEquals(Money(Long.MAX_VALUE), Money(Long.MAX_VALUE - 1) + Money(1))
        assertEquals(Money(Long.MIN_VALUE), Money(Long.MIN_VALUE + 1) - Money(1))
    }

    @Test
    fun `addition and subtraction past the Long limits throw instead of wrapping`() {
        assertThrows(ArithmeticException::class.java) { Money(Long.MAX_VALUE) + Money(1) }
        assertThrows(ArithmeticException::class.java) { Money(Long.MIN_VALUE) - Money(1) }
        assertThrows(ArithmeticException::class.java) { listOf(Money(Long.MAX_VALUE), Money(1)).sumOfMoney { it } }
    }

    @Test
    fun `conversion at the largest amount that fits works and one paisa more throws`() {
        val largest = BigDecimal.valueOf(Long.MAX_VALUE, Money.DECIMALS)
        assertEquals(Money(Long.MAX_VALUE), Money.of(largest))
        assertThrows(ArithmeticException::class.java) { Money.of(largest + BigDecimal("0.01")) }
        assertThrows(ArithmeticException::class.java) { Money.fromDouble(1e17) }
    }

    @Test
    fun `subtraction and comparison work on minor units`() {
        val a = Money(5_000)
        val b = Money(1_250)
        assertEquals(Money(3_750), a - b)
        assertTrue(a > b)
    }

    @Test
    fun `totals are exact for normal amounts`() {
        val txs = listOf(0.1, 0.2).map { Transaction(amount = it, title = "x", category = "other") }
        assertEquals(0.3, txs.totalAmount(), 0.0)
    }

    @Test
    fun `totals of amounts saved before the limits existed don't crash`() {
        val txs = listOf(1e20, 50.0).map { Transaction(amount = it, title = "x", category = "other") }
        assertEquals(1e20 + 50.0, txs.totalAmount(), 0.0)
        assertTrue(listOf(Double.NaN, 1.0).sumOfAmounts { it }.isNaN())
    }
}
