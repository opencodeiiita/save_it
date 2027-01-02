package com.phi.nance.ui.util

import com.phi.nance.domain.model.Money
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ── Money ─────────────────────────────────────────────────────────────────────

/**
 * The amount rounded to 2 decimal places. An amount saved before the input limits existed may be
 * too large for [Money] (shown unrounded) or not a number at all (null), and must not crash the app.
 */
private fun displayValue(amount: Double): BigDecimal? = when {
    !amount.isFinite() -> null
    else -> try {
        Money.fromDouble(amount).toBigDecimal()
    } catch (e: ArithmeticException) {
        BigDecimal.valueOf(amount)
    }
}

/** "5,000" or "1,234.50": whole amounts without decimals, anything else with exactly 2. */
fun formatAmount(amount: Double, locale: Locale = Locale.getDefault()): String {
    val value = displayValue(amount) ?: return amount.toString()
    val decimals = if (value.stripTrailingZeros().scale() <= 0) 0 else Money.DECIMALS
    return NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed        = true
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
        roundingMode          = RoundingMode.HALF_UP
    }.format(value)
}

/** Amount followed by the currency code, the way the home screen shows it: "5,000 INR". */
fun formatMoney(amount: Double, currency: String, locale: Locale = Locale.getDefault()): String =
    "${formatAmount(amount, locale)} $currency"

/** Plain number for pre-filling an amount field: no grouping, always a "." decimal point. */
fun formatAmountForInput(amount: Double): String =
    displayValue(amount)?.stripTrailingZeros()?.toPlainString() ?: ""

// ── Dates ─────────────────────────────────────────────────────────────────────

enum class DatePattern(val pattern: String) {
    TIME("h:mm a"),
    HOUR("h a"),
    WEEKDAY_DAY_MONTH("EEE, d MMM"),
    FULL_WEEKDAY_DAY_MONTH("EEEE, d MMM"),
    DAY_MONTH_YEAR("d MMM yyyy"),
    MONTH("MMMM"),
    MONTH_YEAR("MMMM yyyy"),
    SHORT_MONTH_YEAR("MMM yy"),
    YEAR_MONTH_KEY("yyyy-MM")
}

fun formatDate(timestamp: Long, pattern: DatePattern, locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat(pattern.pattern, locale).format(Date(timestamp))

/** Header for a day of transactions: "Today", "Yesterday", "Mon, 14 Dec" or "14 Dec 2025" for older years. */
fun formatDayHeader(
    timestamp: Long,
    now: Long = System.currentTimeMillis(),
    locale: Locale = Locale.getDefault()
): String {
    val day       = Calendar.getInstance().apply { timeInMillis = timestamp }
    val today     = Calendar.getInstance().apply { timeInMillis = now }
    val yesterday = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        isSameDay(day, today)     -> "Today"
        isSameDay(day, yesterday) -> "Yesterday"
        day.get(Calendar.YEAR) == today.get(Calendar.YEAR) ->
            formatDate(timestamp, DatePattern.WEEKDAY_DAY_MONTH, locale)
        else -> formatDate(timestamp, DatePattern.DAY_MONTH_YEAR, locale)
    }
}

/**
 * Converts a local transaction timestamp to the UTC midnight millis expected by
 * Material 3 `DatePicker`, so the picker highlights the exact local calendar date.
 */
fun localTimestampToDatePickerMillis(
    timestamp: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): Long {
    val local = Calendar.getInstance(timeZone).apply { timeInMillis = timestamp }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

/**
 * Converts the UTC midnight millis returned by Material 3 `DatePicker` into a local
 * transaction timestamp at noon so dates never shift back a day in negative UTC offsets
 * (e.g. Jan 31 UTC midnight becoming Jan 30 in Los Angeles) or hit DST gaps.
 */
fun datePickerMillisToLocalTimestamp(
    utcMillis: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance(timeZone).apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun isSameDay(a: Calendar, b: Calendar) =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
    a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
