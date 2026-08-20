package org.medtroniclabs.uhis.common

import org.junit.Assert.assertEquals
import org.junit.Test

class DateUtilsBlankDobTest {
    @Test
    fun getV2YearMonthAndWeek_blankOrNull_returnsZeros() {
        assertEquals(0, DateUtils.getV2YearMonthAndWeek(null).years)
        assertEquals(0, DateUtils.getV2YearMonthAndWeek("").years)
        assertEquals(0, DateUtils.getV2YearMonthAndWeek("   ").months)
        assertEquals(0, DateUtils.getV2YearMonthAndWeek("not-a-date").days)
    }

    @Test
    fun getYearMonthAndDays_blank_returnsZeros() {
        assertEquals(0, DateUtils.getYearMonthAndDays("").years)
        assertEquals(0, DateUtils.getYearMonthAndDays(null).months)
    }

    @Test
    fun parseDate_blank_returnsNull() {
        assertEquals(null, DateUtils.parseDate(""))
        assertEquals(null, DateUtils.parseDate(null))
    }
}
