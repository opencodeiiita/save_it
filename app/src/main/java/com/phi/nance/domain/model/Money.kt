package com.phi.nance.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * An amount of money held as a whole number of minor units (paise, cents),
 * so adding and comparing amounts never picks up floating-point error.
 *
 * Transactions are still stored as Double in the database. Convert at the
 * boundary with [fromDouble] and [toDouble] and do the arithmetic in between.
 */
@JvmInline
value class Money(val minorUnits: Long) : Comparable<Money> {

    /** @throws ArithmeticException if the result doesn't fit in a Long. */
    operator fun plus(other: Money) = Money(Math.addExact(minorUnits, other.minorUnits))
    /** @throws ArithmeticException if the result doesn't fit in a Long. */
    operator fun minus(other: Money) = Money(Math.subtractExact(minorUnits, other.minorUnits))
    override fun compareTo(other: Money) = minorUnits.compareTo(other.minorUnits)

    fun toBigDecimal(): BigDecimal = BigDecimal.valueOf(minorUnits, DECIMALS)
    fun toDouble(): Double = toBigDecimal().toDouble()

    companion object {
        const val DECIMALS = 2
        val ZERO = Money(0)

        /**
         * Rounds half-up to 2 decimal places, so a stored 0.1 + 0.2 comes back as 0.30.
         * @throws IllegalArgumentException for NaN or infinity, which aren't amounts.
         * @throws ArithmeticException if the amount is too large to hold in minor units.
         */
        fun fromDouble(value: Double): Money {
            require(value.isFinite()) { "Not a valid amount: $value" }
            return of(BigDecimal.valueOf(value))
        }

        /**
         * Rounds half-up to 2 decimal places.
         * @throws ArithmeticException if the amount is too large to hold in minor units.
         */
        fun of(value: BigDecimal): Money =
            Money(value.setScale(DECIMALS, RoundingMode.HALF_UP).movePointRight(DECIMALS).longValueExact())
    }
}

val Transaction.money: Money get() = Money.fromDouble(amount)

inline fun <T> Iterable<T>.sumOfMoney(selector: (T) -> Money): Money =
    fold(Money.ZERO) { total, item -> total + selector(item) }

/**
 * Sum of the amounts, added up in minor units. An amount saved before the input limits existed
 * may not fit in [Money]; then this falls back to a plain Double sum instead of crashing.
 */
inline fun <T> Iterable<T>.sumOfAmounts(amount: (T) -> Double): Double =
    try {
        sumOfMoney { Money.fromDouble(amount(it)) }.toDouble()
    } catch (e: ArithmeticException) {
        sumOf { amount(it) }
    } catch (e: IllegalArgumentException) {
        sumOf { amount(it) }
    }

/** Sum of the transaction amounts, see [sumOfAmounts]. */
fun Iterable<Transaction>.totalAmount(): Double = sumOfAmounts { it.amount }
