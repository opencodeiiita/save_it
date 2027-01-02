package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Recurrence
import java.util.Calendar
import java.util.TimeZone

/**
 * Pure calendar calculator for weekly and monthly recurring transaction dates.
 *
 * Uses [Calendar] instead of `java.time` to stay compatible with `minSdk = 24`
 * without desugaring or new dependencies.
 */
class CalculateRecurringDatesUseCase {

    /**
     * Returns epoch-millisecond timestamps for every due occurrence strictly after
     * the anchor date ([recurrenceAnchorDate] decoded in UTC, or [originalTimestamp] in
     * [timeZone] when null) and strictly after [lastProcessedDate] (if present),
     * up to and including [asOfTimestamp], evaluated as calendar dates in [timeZone].
     */
    operator fun invoke(
        originalTimestamp: Long,
        recurrence: Recurrence,
        lastProcessedDate: Long?,
        asOfTimestamp: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        recurrenceAnchorDate: Long? = null
    ): List<Long> {
        if (recurrence == Recurrence.NONE) return emptyList()

        // Read the stored anchor strictly in UTC so device timezone changes cannot shift
        // the chosen schedule date (e.g. Jan 31 in Los Angeles staying Jan 31 in Kolkata).
        val originalDate = recurrenceAnchorDate
            ?.let { toCalendarDate(it, UTC) }
            ?: toCalendarDate(originalTimestamp, timeZone)
        val todayDate = toCalendarDate(asOfTimestamp, timeZone)
        // Decode the saved cutoff strictly in UTC so it represents a timezone-independent
        // calendar day and never shifts backwards when traveling west (e.g. Kolkata -> LA).
        val cutoffDate = lastProcessedDate?.let { toCalendarDate(it, UTC) }

        if (originalDate >= todayDate) return emptyList()
        if (cutoffDate != null && cutoffDate >= todayDate) return emptyList()

        val dueDates = mutableListOf<Long>()
        when (recurrence) {
            Recurrence.NONE -> return emptyList()
            Recurrence.WEEKLY -> {
                val cal = noonCalendar(originalDate, timeZone)
                while (true) {
                    cal.add(Calendar.DAY_OF_MONTH, DAYS_PER_WEEK)
                    val candidate = CalendarDate(
                        year = cal.get(Calendar.YEAR),
                        month = cal.get(Calendar.MONTH) + 1,
                        day = cal.get(Calendar.DAY_OF_MONTH)
                    )
                    if (candidate > todayDate) break
                    if (cutoffDate == null || candidate > cutoffDate) {
                        dueDates.add(cal.timeInMillis)
                    }
                }
            }
            Recurrence.MONTHLY -> {
                val cal = Calendar.getInstance(timeZone)
                var monthOffset = 1
                while (true) {
                    // Always derive each month from the original day of month so short
                    // months (e.g. Feb 28/29) never permanently shift future occurrences.
                    val candidate = addMonthsAnchored(originalDate, monthOffset, cal)
                    if (candidate > todayDate) break
                    if (cutoffDate == null || candidate > cutoffDate) {
                        dueDates.add(toNoonMillis(candidate, timeZone))
                    }
                    monthOffset++
                }
            }
        }
        return dueDates
    }

    /**
     * Encodes the local calendar date of [timestamp] (evaluated in [timeZone]) as UTC midnight
     * epoch millis. Always decode this cutoff in [UTC] so it stays timezone-independent across
     * travel and DST changes.
     */
    fun toCalendarDayCutoff(
        timestamp: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long = toUtcMidnightMillis(toCalendarDate(timestamp, timeZone))

    private fun toUtcMidnightMillis(date: CalendarDate): Long =
        Calendar.getInstance(UTC).apply {
            clear()
            set(date.year, date.month - 1, date.day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun toCalendarDate(timestamp: Long, timeZone: TimeZone): CalendarDate {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timestamp }
        return CalendarDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun noonCalendar(date: CalendarDate, timeZone: TimeZone): Calendar =
        Calendar.getInstance(timeZone).apply {
            clear()
            set(date.year, date.month - 1, date.day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun toNoonMillis(date: CalendarDate, timeZone: TimeZone): Long =
        noonCalendar(date, timeZone).timeInMillis

    private fun addMonthsAnchored(
        origin: CalendarDate,
        monthOffset: Int,
        cal: Calendar
    ): CalendarDate {
        val totalMonths = origin.year * MONTHS_PER_YEAR + (origin.month - 1) + monthOffset
        val targetYear = Math.floorDiv(totalMonths, MONTHS_PER_YEAR)
        val targetMonth = Math.floorMod(totalMonths, MONTHS_PER_YEAR) + 1
        cal.clear()
        cal.set(targetYear, targetMonth - 1, 1, 12, 0, 0)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return CalendarDate(
            year = targetYear,
            month = targetMonth,
            day = minOf(origin.day, maxDay)
        )
    }

    private data class CalendarDate(
        val year: Int,
        val month: Int,
        val day: Int
    ) : Comparable<CalendarDate> {
        override fun compareTo(other: CalendarDate): Int =
            compareValuesBy(this, other, CalendarDate::year, CalendarDate::month, CalendarDate::day)
    }

    companion object {
        private const val DAYS_PER_WEEK = 7
        private const val MONTHS_PER_YEAR = 12
        private val UTC: TimeZone = TimeZone.getTimeZone("UTC")
    }
}
