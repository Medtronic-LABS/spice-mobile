package org.medtroniclabs.uhis.common

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.time.OffsetDateTime
import java.util.Date
import java.util.TimeZone

@RunWith(Parameterized::class)
class DateUtilsAgeInMonthsTest(
    private val description: String,
    private val zone: String,
    private val start: String,
    private val end: String,
    private val expected: Int,
) {
    private lateinit var originalZone: TimeZone

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    @Test
    fun `complete calendar months retain the existing results`() {
        assertEquals(description, expected, DateUtils.calculateAgeInMonths(date(start), date(end)))
    }

    private fun date(value: String): Date = Date.from(OffsetDateTime.parse(value).toInstant())

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0} [{1}]")
        fun cases(): List<Array<Any>> =
            listOf(
                arrayOf("same instant", "UTC", "2024-01-15T12:00:00Z", "2024-01-15T12:00:00Z", 0),
                arrayOf("partial month", "UTC", "2024-01-15T12:00:00Z", "2024-02-14T12:00:00Z", 0),
                arrayOf("exact month", "UTC", "2024-01-15T12:00:00Z", "2024-02-15T12:00:00Z", 1),
                arrayOf("before anniversary", "UTC", "2024-01-15T12:00:00Z", "2024-02-15T11:59:59.999Z", 0),
                arrayOf("after anniversary", "UTC", "2024-01-15T12:00:00Z", "2024-02-15T12:00:00.001Z", 1),
                arrayOf("common year end", "UTC", "2023-01-31T12:00:00Z", "2023-02-28T12:00:00Z", 1),
                arrayOf("leap year end", "UTC", "2024-01-31T12:00:00Z", "2024-02-29T12:00:00Z", 1),
                arrayOf("leap year before end", "UTC", "2024-01-31T12:00:00Z", "2024-02-28T12:00:00Z", 0),
                arrayOf("shorter month end", "UTC", "2024-03-31T12:00:00Z", "2024-04-30T12:00:00Z", 1),
                arrayOf("longer month", "UTC", "2024-04-30T12:00:00Z", "2024-05-30T12:00:00Z", 1),
                arrayOf("end before time", "UTC", "2024-01-31T12:00:00Z", "2024-02-29T11:59:59.999Z", 0),
                arrayOf("leap birthday", "UTC", "2024-02-29T12:00:00Z", "2025-02-28T12:00:00Z", 12),
                arrayOf("leap century", "UTC", "2000-01-31T00:00:00Z", "2000-02-29T00:00:00Z", 1),
                arrayOf("non leap century", "UTC", "2100-01-31T00:00:00Z", "2100-02-28T00:00:00Z", 1),
                arrayOf("total months", "UTC", "2020-01-01T00:00:00Z", "2026-12-01T00:00:00Z", 83),
                arrayOf("year boundary", "UTC", "2023-12-31T00:00:00Z", "2024-01-31T00:00:00Z", 1),
                arrayOf("before midnight", "UTC", "2024-01-01T00:00:00Z", "2024-01-31T23:59:59.999Z", 0),
                arrayOf("midnight", "UTC", "2024-01-01T00:00:00Z", "2024-02-01T00:00:00Z", 1),
                arrayOf("reverse month", "UTC", "2024-02-15T12:00:00Z", "2024-01-15T12:00:00Z", -1),
                arrayOf("reverse partial", "UTC", "2024-02-14T12:00:00Z", "2024-01-15T12:00:00Z", 0),
                arrayOf("reverse month end", "UTC", "2024-02-29T12:00:00Z", "2024-01-31T12:00:00Z", -1),
                arrayOf("Dhaka midnight", "Asia/Dhaka", "2024-01-31T18:00:00Z", "2024-02-29T18:00:00Z", 1),
                arrayOf("Dhaka day end", "Asia/Dhaka", "2024-01-31T18:00:00Z", "2024-02-29T17:59:59.999Z", 0),
                arrayOf("UTC same inputs", "UTC", "2024-01-31T18:00:00Z", "2024-02-29T17:59:59.999Z", 0),
                arrayOf("UTC month end", "UTC", "2024-01-31T00:00:00Z", "2024-02-29T00:00:00Z", 1),
                arrayOf("Los Angeles same inputs", "America/Los_Angeles", "2024-01-31T00:00:00Z", "2024-02-29T00:00:00Z", 0),
                arrayOf("Dhaka same inputs", "Asia/Dhaka", "2024-01-31T00:00:00Z", "2024-02-29T00:00:00Z", 1),
                arrayOf("India offset", "Asia/Kolkata", "2024-01-01T00:00:00+05:30", "2024-02-01T00:00:00+05:30", 1),
                arrayOf("spring DST", "America/New_York", "2024-02-10T12:00:00-05:00", "2024-03-10T12:00:00-04:00", 1),
                arrayOf("spring before time", "America/New_York", "2024-02-10T12:00:00-05:00", "2024-03-10T11:59:59-04:00", 0),
                arrayOf("autumn DST", "America/New_York", "2024-10-03T12:00:00-04:00", "2024-11-03T12:00:00-05:00", 1),
                arrayOf("DST gap wall time", "America/New_York", "2024-02-10T02:30:00-05:00", "2024-03-10T03:00:00-04:00", 1),
                arrayOf("DST overlap wall time", "America/New_York", "2024-10-03T01:30:00-04:00", "2024-11-03T01:30:00-05:00", 1),
                arrayOf("eighteen month anniversary", "UTC", "2023-01-31T00:00:00Z", "2024-07-31T00:00:00Z", 18),
                arrayOf("before eighteen months", "UTC", "2023-01-31T00:00:00Z", "2024-07-30T23:59:59.999Z", 17),
                arrayOf("overlap reverses local clock", "America/New_York", "2024-11-03T01:30:00-04:00", "2024-11-03T01:15:00-05:00", 0),
                arrayOf("reverse within overlap", "America/New_York", "2024-11-03T01:15:00-05:00", "2024-11-03T01:30:00-04:00", 0),
                arrayOf("different input offsets", "UTC", "2024-01-15T18:00:00+06:00", "2024-02-15T07:00:00-05:00", 1),
            )
    }
}
