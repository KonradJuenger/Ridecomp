package com.ridecomp.ui.component

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PickerSheetsTest {
    @Test
    fun `month starts under its own weekday`() {
        // 1 December 2026 is a Tuesday.
        val december = YearMonth.of(2026, 12)

        assertEquals(LocalDate.of(2026, 12, 1), monthCells(december, DayOfWeek.SUNDAY)[2])
        assertEquals(LocalDate.of(2026, 12, 1), monthCells(december, DayOfWeek.MONDAY)[1])
        assertNull(monthCells(december, DayOfWeek.MONDAY)[0])
    }

    @Test
    fun `every month has all its days in six weeks`() {
        val months = List(24) { YearMonth.of(2027, 1).plusMonths(it.toLong()) }

        months.forEach { month ->
            DayOfWeek.entries.forEach { firstDay ->
                val cells = monthCells(month, firstDay)
                assertEquals(42, cells.size)
                assertEquals(month.lengthOfMonth(), cells.filterNotNull().size)
            }
        }
    }

    @Test
    fun `minutes go by five and keep the time set before`() {
        assertEquals(12, minuteChoices(30).size)
        assertEquals(listOf(0, 5, 7, 10), minuteChoices(7).take(4))
    }
}
