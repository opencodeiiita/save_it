package com.phi.nance.domain.model

import java.math.BigDecimal

/**
 * Checks an amount typed into a form, so nothing that [Money] can't hold gets saved.
 *
 * Plain digits with an optional decimal part only: "NaN", "Infinity" and "1e9", which
 * String.toDouble() would accept, are rejected.
 */
object AmountInput {

    /** Largest amount for one transaction or one friend balance. */
    val MAX_AMOUNT: BigDecimal = BigDecimal("9999999")

    /** Spending limits and account balances stand for many transactions, so they get more room. */
    val MAX_TOTAL: BigDecimal = BigDecimal("999999999999")

    sealed interface Result {
        data class Valid(val amount: Double) : Result
        data class Invalid(val message: String) : Result
    }

    /**
     * @param max the largest amount allowed.
     * @param allowZero accept 0, for optional fields where 0 means "not set".
     */
    fun parse(text: String, max: BigDecimal = MAX_AMOUNT, allowZero: Boolean = false): Result {
        val trimmed = text.trim()
        if (!numberPattern.matches(trimmed)) return Result.Invalid("Enter a valid amount")
        val value = BigDecimal(trimmed)
        return when {
            value.stripTrailingZeros().scale() > Money.DECIMALS ->
                Result.Invalid("Amounts can have at most 2 decimal places")
            value.signum() == 0 && !allowZero -> Result.Invalid("Amount must be more than 0")
            value > max -> Result.Invalid("Amount can't be more than %,d".format(max.toLong()))
            else -> Result.Valid(value.toDouble())
        }
    }

    /** For optional fields (spending limits, starting balance): blank or 0 means "not set". */
    fun parseOptional(text: String): Result =
        if (text.isBlank()) Result.Valid(0.0) else parse(text, MAX_TOTAL, allowZero = true)

    // "12", "12.5", and also "12." and ".5", which the old toDoubleOrNull() check accepted
    private val numberPattern = Regex("""^(?:\d+\.?\d*|\.\d+)$""")
}

/** The error to show under an amount field, or null when the text is fine. */
fun AmountInput.Result.errorOrNull(): String? = (this as? AmountInput.Result.Invalid)?.message
