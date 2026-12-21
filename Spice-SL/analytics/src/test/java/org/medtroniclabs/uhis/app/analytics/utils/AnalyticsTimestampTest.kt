package org.medtroniclabs.uhis.app.analytics.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class AnalyticsTimestampTest {
    @Test
    fun utcWriteUsesSpaceSeparatedFormat() {
        val instant = Instant.parse("2026-09-01T07:59:18.000Z")
        assertEquals("2026-09-01 07:59:18", AnalyticsUtils.getCurrentDateTimeInUTC(instant))
    }

    @Test
    fun kolkataOffsetIsPlus330() {
        val instant = Instant.parse("2026-09-01T07:59:18.000Z")
        val parameter = parameter(ZoneId.of("Asia/Kolkata"), instant)
        assertEquals("Asia/Kolkata", parameter[AnalyticsDefinedParams.DEVICE_TIME_ZONE])
        assertEquals(330, parameter[AnalyticsDefinedParams.UTC_OFFSET_MINUTES])
    }

    @Test
    fun dhakaOffsetIsPlus360() {
        val instant = Instant.parse("2026-09-01T07:59:18.000Z")
        val parameter = parameter(ZoneId.of("Asia/Dhaka"), instant)
        assertEquals(360, parameter[AnalyticsDefinedParams.UTC_OFFSET_MINUTES])
    }

    @Test
    fun newYorkOffsetFollowsDaylightSaving() {
        val winter = Instant.parse("2026-01-15T17:00:00Z")
        val summer = Instant.parse("2026-07-15T16:00:00Z")
        val zone = ZoneId.of("America/New_York")
        assertEquals(-300, AnalyticsUtils.utcOffsetMinutes(zone, winter))
        assertEquals(-240, AnalyticsUtils.utcOffsetMinutes(zone, summer))
    }

    @Test
    fun englishAndBengaliWriteTheSameUtcString() {
        val instant = Instant.parse("2026-09-01T07:59:18.123Z")
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            val english = AnalyticsUtils.getCurrentDateTimeInUTC(instant)
            Locale.setDefault(Locale.forLanguageTag("bn-BD"))
            val bengali = AnalyticsUtils.getCurrentDateTimeInUTC(instant)
            assertEquals("2026-09-01 07:59:18", english)
            assertEquals(english, bengali)
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun laterZoneChangeDoesNotRewriteSavedTime() {
        val instant = Instant.parse("2026-09-01T07:59:18.000Z")
        val saved = parameter(ZoneId.of("Asia/Kolkata"), instant)
        parameter(ZoneId.of("America/New_York"), Instant.parse("2026-01-15T17:00:00Z"))
        assertEquals("2026-09-01 07:59:18", saved[AnalyticsDefinedParams.START_TIME])
        assertEquals("2026-09-01 07:59:18", saved[AnalyticsDefinedParams.END_TIME])
        assertEquals("Asia/Kolkata", saved[AnalyticsDefinedParams.DEVICE_TIME_ZONE])
        assertEquals(330, saved[AnalyticsDefinedParams.UTC_OFFSET_MINUTES])
    }

    @Test
    fun createdAtParsesAsUtc() {
        val parsed = AnalyticsUtils.parseCreatedAtUtcMillis("2026-09-01 07:59:18")
        assertEquals(Instant.parse("2026-09-01T07:59:18Z").toEpochMilli(), parsed)
    }

    @Test
    fun zFormatDoesNotParse() {
        assertNull(AnalyticsUtils.parseCreatedAtUtcMillis("2026-09-01T07:59:18.000Z"))
    }

    @Test
    fun bengaliDigitsDoNotParseAndAreNotShifted() {
        assertNull(AnalyticsUtils.parseCreatedAtUtcMillis("২০২৬-০৯-০১ ০৭:৫৯:১৮"))
    }

    private fun parameter(
        zone: ZoneId,
        instant: Instant,
    ): Map<String, Any?> =
        AnalyticsUtils.createEventParameter(
            startTime = AnalyticsUtils.getCurrentDateTimeInUTC(instant),
            zone = zone,
            instant = instant,
        )
}
