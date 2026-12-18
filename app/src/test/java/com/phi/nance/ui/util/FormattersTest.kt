package com.phi.nance.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class FormattersTest {

    private fun timestamp(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, 0)
        }.timeInMillis

    @Test
    fun `whole amounts have no decimals and are grouped`() {
        assertEquals("120", formatAmount(120.0, Locale.US))
        assertEquals("5,000", formatAmount(5000.0, Locale.US))
    }

    @Test
    fun `fractional amounts always show two decimals`() {
        assertEquals("1,234.50", formatAmount(1234.5, Locale.US))
        assertEquals("0.30", formatAmount(0.1 + 0.2, Locale.US))
    }

    @Test
    fun `formatting follows the locale`() {
        assertEquals("1.234,50", formatAmount(1234.5, Locale.GERMANY))
    }

    @Test
    fun `currency code goes after the amount everywhere`() {
        assertEquals("5,000 INR", formatMoney(5000.0, "INR", Locale.US))
    }

    @Test
    fun `input formatting is plain and parseable`() {
        assertEquals("120", formatAmountForInput(120.0))
        assertEquals("250.5", formatAmountForInput(250.5))
        assertEquals("9999999", formatAmountForInput(9_999_999.0))
        assertEquals(1234.5, formatAmountForInput(1234.5).toDouble(), 0.0)
    }

    @Test
    fun `amounts saved before the limits existed are shown, not crashed on`() {
        assertEquals("100,000,000,000,000,000,000", formatAmount(1e20, Locale.US))
        assertEquals("100000000000000000000", formatAmountForInput(1e20))
        assertEquals("NaN", formatAmount(Double.NaN, Locale.US))
        assertEquals("", formatAmountForInput(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `dates use the given pattern`() {
        val ts = timestamp(2026, Calendar.DECEMBER, 15)
        assertEquals("15 Dec 2026", formatDate(ts, DatePattern.DAY_MONTH_YEAR, Locale.US))
        assertEquals("December 2026", formatDate(ts, DatePattern.MONTH_YEAR, Locale.US))
        assertEquals("2026-12", formatDate(ts, DatePattern.YEAR_MONTH_KEY, Locale.US))
    }

    @Test
    fun `day headers are relative for today and yesterday`() {
        val now = timestamp(2026, Calendar.DECEMBER, 15)
        assertEquals("Today", formatDayHeader(timestamp(2026, Calendar.DECEMBER, 15, 1), now, Locale.US))
        assertEquals("Yesterday", formatDayHeader(timestamp(2026, Calendar.DECEMBER, 14, 23), now, Locale.US))
        assertEquals("Tue, 1 Dec", formatDayHeader(timestamp(2026, Calendar.DECEMBER, 1), now, Locale.US))
        assertEquals("10 Jun 2025", formatDayHeader(timestamp(2025, Calendar.JUNE, 10), now, Locale.US))
    }

    @Test
    fun `yesterday works across a year boundary`() {
        val now = timestamp(2027, Calendar.JANUARY, 1, 0)
        assertEquals("Yesterday", formatDayHeader(timestamp(2026, Calendar.DECEMBER, 31, 23), now, Locale.US))
    }
}
