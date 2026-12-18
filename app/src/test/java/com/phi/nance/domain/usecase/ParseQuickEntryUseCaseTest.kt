package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class ParseQuickEntryUseCaseTest {

    private val parse = ParseQuickEntryUseCase()

    private fun valid(input: String): Transaction =
        when (val result = parse(input)) {
            is ParseQuickEntryUseCase.Result.Success -> result.transaction
            is ParseQuickEntryUseCase.Result.Failure -> throw AssertionError("\"$input\" was rejected: ${result.error}")
        }

    private fun error(input: String): QuickEntryError =
        when (val result = parse(input)) {
            is ParseQuickEntryUseCase.Result.Failure -> result.error
            is ParseQuickEntryUseCase.Result.Success -> throw AssertionError("\"$input\" was accepted: ${result.transaction}")
        }

    // ── Valid entries ─────────────────────────────────────────────────────────

    @Test
    fun `expense with a category`() {
        val tx = valid("120 Coffee #food")
        assertEquals(120.0, tx.amount, 0.0)
        assertEquals("Coffee", tx.title)
        assertEquals("food", tx.category)
        assertEquals(TransactionType.EXPENSE, tx.type)
    }

    @Test
    fun `decimal amount keeps its cents`() {
        val tx = valid("250.50 Groceries #shopping")
        assertEquals(250.50, tx.amount, 0.0)
        assertEquals("shopping", tx.category)
    }

    @Test
    fun `leading minus records income`() {
        val tx = valid("-5000 Salary")
        assertEquals(5000.0, tx.amount, 0.0)
        assertEquals(TransactionType.INCOME, tx.type)
        assertEquals("other", tx.category)
    }

    @Test
    fun `income tag records income in the Other category`() {
        val tx = valid("salary 5000 #income")
        assertEquals(TransactionType.INCOME, tx.type)
        assertEquals("other", tx.category)
        assertEquals("salary", tx.title)
    }

    @Test
    fun `extra spaces and tabs are collapsed`() {
        assertEquals("Lunch", valid("150   Lunch #food").title)
        assertEquals("filter coffee", valid("  filter \t coffee   80 ").title)
    }

    @Test
    fun `tokens can come in any order`() {
        val expected = valid("120 pizza #food")
        listOf("pizza 120 #food", "#food pizza 120").forEach { input ->
            val tx = valid(input)
            assertEquals(input, expected.amount, tx.amount, 0.0)
            assertEquals(input, expected.title, tx.title)
            assertEquals(input, expected.category, tx.category)
        }
    }

    @Test
    fun `category tags are case insensitive and the last one wins`() {
        assertEquals("food", valid("90 snack #FOOD").category)
        assertEquals("shopping", valid("90 snack #food #shopping").category)
    }

    @Test
    fun `bare amount keeps the default title`() {
        assertEquals("Expense", valid("120").title)
        assertEquals("Income", valid("-120").title)
    }

    @Test
    fun `numbers after the amount stay in the title`() {
        val tx = valid("120 pizza 2 slices")
        assertEquals(120.0, tx.amount, 0.0)
        assertEquals("pizza 2 slices", tx.title)
    }

    @Test
    fun `a lone hash is ignored`() {
        val tx = valid("120 coffee #")
        assertEquals("coffee", tx.title)
        assertEquals("other", tx.category)
    }

    @Test
    fun `largest allowed amount is accepted`() {
        assertEquals(9_999_999.0, valid("9999999 car").amount, 0.0)
    }

    // ── Invalid entries ───────────────────────────────────────────────────────

    @Test
    fun `empty input is rejected`() {
        assertEquals(QuickEntryError.Empty, error(""))
        assertEquals(QuickEntryError.Empty, error("   "))
    }

    @Test
    fun `missing amount is rejected`() {
        assertEquals(QuickEntryError.MissingAmount, error("Coffee"))
        assertEquals(QuickEntryError.MissingAmount, error("Coffee #food"))
    }

    @Test
    fun `zero amount is rejected`() {
        assertEquals(QuickEntryError.ZeroAmount, error("0 Coffee"))
        assertEquals(QuickEntryError.ZeroAmount, error("0.00 Coffee"))
        assertEquals(QuickEntryError.ZeroAmount, error("-0 refund"))
    }

    @Test
    fun `malformed numbers are rejected instead of becoming the title`() {
        assertEquals(QuickEntryError.InvalidAmount("12.5.6"), error("12.5.6 Food"))
        assertEquals(QuickEntryError.InvalidAmount("12."), error("12. Food"))
        assertEquals(QuickEntryError.InvalidAmount("1,200"), error("1,200 rent"))
    }

    @Test
    fun `more than two decimal places is rejected`() {
        assertEquals(QuickEntryError.TooManyDecimals, error("10.555 tea"))
    }

    @Test
    fun `amounts above the limit are rejected without overflowing`() {
        assertEquals(QuickEntryError.AmountTooLarge, error("10000000 car"))
        assertEquals(QuickEntryError.AmountTooLarge, error("99999999999999999999999 car"))
    }

    @Test
    fun `unknown category is rejected`() {
        assertEquals(QuickEntryError.UnknownCategory("fod"), error("120 Coffee #fod"))
    }
}
