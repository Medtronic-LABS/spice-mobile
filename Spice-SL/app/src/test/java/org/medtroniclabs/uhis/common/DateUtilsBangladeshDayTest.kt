package org.medtroniclabs.uhis.common

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZonedDateTime
import java.util.TimeZone

class DateUtilsBangladeshDayTest {
    private lateinit var deviceZone: TimeZone

    private fun dhaka(
        day: Int,
        hour: Int,
        minute: Int = 0,
    ): Long = ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, DateUtils.BANGLADESH_ZONE).toInstant().toEpochMilli()

    @Before
    fun setUp() {
        deviceZone = TimeZone.getDefault()
        // A device far from Bangladesh, so the device day and the Bangladesh day differ.
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(deviceZone)
    }

    @Test
    fun `start of day is Bangladesh midnight whatever the device timezone`() {
        assertEquals(dhaka(day = 7, hour = 0), DateUtils.startOfDayInBangladeshMillis(dhaka(day = 7, hour = 0, minute = 30)))
        assertEquals(dhaka(day = 7, hour = 0), DateUtils.startOfDayInBangladeshMillis(dhaka(day = 7, hour = 23, minute = 59)))
    }

    @Test
    fun `today covers the Bangladesh calendar day only`() {
        val now = dhaka(day = 7, hour = 10)
        assertTrue(DateUtils.isTodayInBangladesh(dhaka(day = 7, hour = 0), now))
        assertTrue(DateUtils.isTodayInBangladesh(dhaka(day = 7, hour = 23, minute = 59), now))
        assertFalse(DateUtils.isTodayInBangladesh(dhaka(day = 6, hour = 23, minute = 59), now))
        assertFalse(DateUtils.isTodayInBangladesh(dhaka(day = 8, hour = 0), now))
    }
}
