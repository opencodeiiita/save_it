package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Recurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CalculateRecurringDatesUseCaseTest {

    private val calculator = CalculateRecurringDatesUseCase()
    private val utc = TimeZone.getTimeZone("UTC")
    private val newYork = TimeZone.getTimeZone("America/New_York")
    private val kolkata = TimeZone.getTimeZone("Asia/Kolkata")
    private val losAngeles = TimeZone.getTimeZone("America/Los_Angeles")

    private fun millis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 9,
        minute: Int = 0,
        timeZone: TimeZone = utc
    ): Long = Calendar.getInstance(timeZone).apply {
        clear()
        set(year, month - 1, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun ymd(timestamp: Long, timeZone: TimeZone = utc): Triple<Int, Int, Int> =
        Calendar.getInstance(timeZone).run {
            timeInMillis = timestamp
            Triple(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))
        }

    @Test
    fun `weekly generates all missed occurrences up to app open date`() {
        val result = calculator(
            originalTimestamp = millis(2027, 1, 1),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 1, 22),
            timeZone = utc
        )

        assertEquals(
            listOf(Triple(2027, 1, 8), Triple(2027, 1, 15), Triple(2027, 1, 22)),
            result.map { ymd(it) }
        )
    }

    @Test
    fun `weekly opened between occurrences stops at latest due date`() {
        val result = calculator(
            originalTimestamp = millis(2027, 1, 1),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 1, 23),
            timeZone = utc
        )

        assertEquals(
            listOf(Triple(2027, 1, 8), Triple(2027, 1, 15), Triple(2027, 1, 22)),
            result.map { ymd(it) }
        )
    }

    @Test
    fun `weekly opened before first due date returns empty`() {
        val result = calculator(
            originalTimestamp = millis(2027, 1, 1),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 1, 7),
            timeZone = utc
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun `monthly Jan 31 2027 clamps Feb to 28 and restores Mar 31 and Apr 30`() {
        val result = calculator(
            originalTimestamp = millis(2027, 1, 31),
            recurrence = Recurrence.MONTHLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 5, 1),
            timeZone = utc
        )

        assertEquals(
            listOf(
                Triple(2027, 2, 28),
                Triple(2027, 3, 31),
                Triple(2027, 4, 30)
            ),
            result.map { ymd(it) }
        )
    }

    @Test
    fun `monthly Jan 30 2027 clamps Feb to 28 and restores Mar 30 and Apr 30`() {
        val result = calculator(
            originalTimestamp = millis(2027, 1, 30),
            recurrence = Recurrence.MONTHLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 5, 1),
            timeZone = utc
        )

        assertEquals(
            listOf(
                Triple(2027, 2, 28),
                Triple(2027, 3, 30),
                Triple(2027, 4, 30)
            ),
            result.map { ymd(it) }
        )
    }

    @Test
    fun `monthly Jan 31 2028 leap year uses Feb 29 then Mar 31 and Apr 30`() {
        val result = calculator(
            originalTimestamp = millis(2028, 1, 31),
            recurrence = Recurrence.MONTHLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2028, 5, 1),
            timeZone = utc
        )

        assertEquals(
            listOf(
                Triple(2028, 2, 29),
                Triple(2028, 3, 31),
                Triple(2028, 4, 30)
            ),
            result.map { ymd(it) }
        )
    }

    @Test
    fun `future original date produces zero entries`() {
        val weekly = calculator(
            originalTimestamp = millis(2027, 2, 1),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 1, 15),
            timeZone = utc
        )
        val monthly = calculator(
            originalTimestamp = millis(2027, 2, 1),
            recurrence = Recurrence.MONTHLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 1, 15),
            timeZone = utc
        )

        assertTrue(weekly.isEmpty())
        assertTrue(monthly.isEmpty())
    }

    @Test
    fun `recurrence NONE produces zero entries`() {
        val result = calculator(
            originalTimestamp = millis(2026, 1, 1),
            recurrence = Recurrence.NONE,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 1, 1),
            timeZone = utc
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun `same-day execution after processing produces zero entries`() {
        val processed = calculator.toCalendarDayCutoff(millis(2027, 1, 22, hour = 8), utc)
        val result = calculator(
            originalTimestamp = millis(2027, 1, 1),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = processed,
            asOfTimestamp = millis(2027, 1, 22, hour = 23, minute = 59),
            timeZone = utc
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun `lastProcessedDate skips earlier occurrences and resumes from next due date`() {
        val result = calculator(
            originalTimestamp = millis(2027, 1, 1),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = millis(2027, 1, 15),
            asOfTimestamp = millis(2027, 1, 29),
            timeZone = utc
        )

        assertEquals(
            listOf(Triple(2027, 1, 22), Triple(2027, 1, 29)),
            result.map { ymd(it) }
        )
    }

    @Test
    fun `due date is generated on same day even when original time of day is later`() {
        val result = calculator(
            originalTimestamp = millis(2027, 1, 1, hour = 23, minute = 30),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 1, 8, hour = 0, minute = 5),
            timeZone = utc
        )

        assertEquals(listOf(Triple(2027, 1, 8)), result.map { ymd(it) })
    }

    @Test
    fun `weekly and monthly cross year boundary correctly`() {
        val weekly = calculator(
            originalTimestamp = millis(2026, 12, 25),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 1, 10),
            timeZone = utc
        )
        val monthly = calculator(
            originalTimestamp = millis(2026, 12, 15),
            recurrence = Recurrence.MONTHLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 2, 15),
            timeZone = utc
        )

        assertEquals(listOf(Triple(2027, 1, 1), Triple(2027, 1, 8)), weekly.map { ymd(it) })
        assertEquals(listOf(Triple(2027, 1, 15), Triple(2027, 2, 15)), monthly.map { ymd(it) })
    }

    @Test
    fun `DST spring-forward and fall-back keep exact calendar days`() {
        // US DST starts 2027-03-14 (23-hour day) and ends 2027-11-07 (25-hour day).
        val springResult = calculator(
            originalTimestamp = millis(2027, 3, 7, hour = 2, minute = 30, timeZone = newYork),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 3, 21, hour = 10, timeZone = newYork),
            timeZone = newYork
        )
        assertEquals(
            listOf(Triple(2027, 3, 14), Triple(2027, 3, 21)),
            springResult.map { ymd(it, newYork) }
        )

        val fallResult = calculator(
            originalTimestamp = millis(2027, 11, 1, hour = 1, minute = 30, timeZone = newYork),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = null,
            asOfTimestamp = millis(2027, 11, 15, hour = 10, timeZone = newYork),
            timeZone = newYork
        )
        assertEquals(
            listOf(Triple(2027, 11, 8), Triple(2027, 11, 15)),
            fallResult.map { ymd(it, newYork) }
        )
    }

    @Test
    fun `cutoff stays on Jan 8 after traveling from Kolkata to Los Angeles`() {
        val original = millis(2027, 1, 1, hour = 15, timeZone = kolkata)
        val processedInKolkata = calculator.toCalendarDayCutoff(
            millis(2027, 1, 8, hour = 12, timeZone = kolkata),
            kolkata
        )

        // Same day in Los Angeles must not replay Jan 8.
        val sameDayInLa = calculator(
            originalTimestamp = original,
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = processedInKolkata,
            asOfTimestamp = millis(2027, 1, 8, hour = 9, timeZone = losAngeles),
            timeZone = losAngeles
        )
        assertTrue(sameDayInLa.isEmpty())

        // Next day in Los Angeles must still not replay Jan 8.
        val nextDayInLa = calculator(
            originalTimestamp = original,
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = processedInKolkata,
            asOfTimestamp = millis(2027, 1, 9, hour = 9, timeZone = losAngeles),
            timeZone = losAngeles
        )
        assertTrue(nextDayInLa.isEmpty())

        // Next scheduled week in Los Angeles generates Jan 15 only.
        val nextWeekInLa = calculator(
            originalTimestamp = original,
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = processedInKolkata,
            asOfTimestamp = millis(2027, 1, 15, hour = 9, timeZone = losAngeles),
            timeZone = losAngeles
        )
        assertEquals(listOf(Triple(2027, 1, 15)), nextWeekInLa.map { ymd(it, losAngeles) })
    }

    @Test
    fun `clock moved behind lastProcessedDate produces zero entries`() {
        val result = calculator(
            originalTimestamp = millis(2027, 1, 1),
            recurrence = Recurrence.WEEKLY,
            lastProcessedDate = millis(2027, 1, 22),
            asOfTimestamp = millis(2027, 1, 15),
            timeZone = utc
        )

        assertTrue(result.isEmpty())
    }
}
