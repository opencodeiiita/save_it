package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import java.math.BigDecimal

/**
 * Parses quick-entry strings into a Transaction.
 * Tokens can appear in any order:
 *   amount  — the first number, optional decimals (max 2), optional leading minus
 *   #tag    — word prefixed with # maps to a Category (#income marks income)
 *   name    — everything else, joined with single spaces
 *
 * Examples:
 *   "120 pizza #food"     → expense ₹120  "pizza"   FOOD
 *   "pizza 120 #food"     → expense ₹120  "pizza"   FOOD
 *   "#food pizza 120"     → expense ₹120  "pizza"   FOOD
 *   "salary 5000 #income" → income  ₹5000 "salary"  OTHER  (type=INCOME, #income is not a category)
 *   "-500 refund"         → income  ₹500  "refund"  OTHER
 *   "120"                 → expense ₹120  "Expense" OTHER
 *
 * Rejected: no amount, zero, malformed numbers ("12.5.6"), more than 2 decimals,
 * amounts above [MAX_AMOUNT] and unknown #tags.
 */
class ParseQuickEntryUseCase {

    sealed interface Result {
        data class Success(val transaction: Transaction) : Result
        data class Failure(val error: QuickEntryError) : Result
    }

    operator fun invoke(input: String): Result {
        val tokens = input.trim().split(whitespace).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return fail(QuickEntryError.Empty)

        var amountToken: String? = null
        var categorySlug: String? = null
        val nameParts = mutableListOf<String>()

        for (token in tokens) {
            when {
                token.startsWith("#") -> {
                    // Last #tag wins if user types more than one
                    val slug = token.removePrefix("#")
                    if (slug.isNotBlank()) categorySlug = slug
                }
                // First number is the amount; later numbers become part of the name
                amountToken == null && looksNumeric.matches(token) -> amountToken = token
                else -> nameParts += token
            }
        }

        if (amountToken == null) return fail(QuickEntryError.MissingAmount)
        if (!numberPattern.matches(amountToken)) return fail(QuickEntryError.InvalidAmount(amountToken))

        val value = BigDecimal(amountToken)
        val absValue = value.abs()
        if (absValue.stripTrailingZeros().scale() > Money.DECIMALS) return fail(QuickEntryError.TooManyDecimals)
        if (absValue.signum() == 0) return fail(QuickEntryError.ZeroAmount)
        if (absValue > MAX_AMOUNT) return fail(QuickEntryError.AmountTooLarge)

        val isIncomeSlug = categorySlug.equals("income", ignoreCase = true)
        val category = when {
            categorySlug == null || isIncomeSlug -> Category.OTHER
            else -> Category.entries.firstOrNull { it.name.equals(categorySlug, ignoreCase = true) }
                ?: return fail(QuickEntryError.UnknownCategory(categorySlug))
        }
        val type = if (isIncomeSlug || value.signum() < 0) TransactionType.INCOME else TransactionType.EXPENSE
        val title = nameParts.joinToString(" ").ifBlank { if (type == TransactionType.INCOME) "Income" else "Expense" }

        return Result.Success(
            Transaction(
                amount   = absValue.toDouble(),
                title    = title,
                category = category.name.lowercase(),
                type     = type
            )
        )
    }

    private fun fail(error: QuickEntryError) = Result.Failure(error)

    companion object {
        /** Same upper limit as every other amount field and the SMS/notification parser. */
        val MAX_AMOUNT: BigDecimal = AmountInput.MAX_AMOUNT

        private val whitespace = Regex("""\s+""")
        private val numberPattern = Regex("""^-?\d+(?:\.\d+)?$""")
        // Anything made of digits, dots and commas, so "12.5.6" is reported instead of becoming the title
        private val looksNumeric = Regex("""^-?[\d.,]*\d[\d.,]*$""")
    }
}

sealed class QuickEntryError(val message: String) {
    data object Empty : QuickEntryError("Type an amount and a title, e.g. coffee 120 #food")
    data object MissingAmount : QuickEntryError("Add an amount, e.g. coffee 120 #food")
    data class InvalidAmount(val token: String) : QuickEntryError("\"$token\" isn't a valid amount")
    data object TooManyDecimals : QuickEntryError("Amounts can have at most 2 decimal places")
    data object ZeroAmount : QuickEntryError("Amount must be more than 0")
    data object AmountTooLarge : QuickEntryError(
        "Amount can't be more than %,d".format(ParseQuickEntryUseCase.MAX_AMOUNT.toLong())
    )
    data class UnknownCategory(val tag: String) : QuickEntryError("#$tag isn't a category")
    data object SaveFailed : QuickEntryError("Couldn't save that, please try again")
}
