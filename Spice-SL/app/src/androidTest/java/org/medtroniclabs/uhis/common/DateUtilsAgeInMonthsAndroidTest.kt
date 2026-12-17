package org.medtroniclabs.uhis.common

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.OffsetDateTime
import java.util.Date
import java.util.TimeZone

@RunWith(AndroidJUnit4::class)
class DateUtilsAgeInMonthsAndroidTest {
    @Test
    fun desugaredMonthAgePreservesLeapDayAndDeviceZoneOnAndroid() {
        val originalZone = TimeZone.getDefault()
        try {
            val start = Date.from(OffsetDateTime.parse("2024-01-31T00:00:00Z").toInstant())
            val end = Date.from(OffsetDateTime.parse("2024-02-29T00:00:00Z").toInstant())
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Dhaka"))
            assertEquals(1, DateUtils.calculateAgeInMonths(start, end))
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
            assertEquals(0, DateUtils.calculateAgeInMonths(start, end))
        } finally {
            TimeZone.setDefault(originalZone)
        }
    }
}
