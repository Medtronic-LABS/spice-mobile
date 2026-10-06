package org.medtroniclabs.uhis.db.converters

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.medtroniclabs.uhis.db.entity.MemberAssessmentObservations

/**
 * Round-trip coverage for [OfflineStatusTypeConverter] after switching every method to share one
 * [com.google.gson.Gson] instance instead of constructing a fresh one per call (UHIS-2678 - that
 * per-call construction measured ~3.9s of a ~5s phase for 6058 rows during first-time sync). These
 * tests exist to confirm that sharing the instance didn't change what gets serialized.
 */
class OfflineStatusTypeConverterTest {
    private val converter = OfflineStatusTypeConverter()

    @Test
    fun arrayList_roundTrips_throughFromArrayListAndFromString() {
        val original = arrayListOf("HIGH_RISK_PW", "GLASSES_SOLD")
        val json = converter.fromArrayList(original)
        assertEquals(original, converter.fromString(json))
    }

    @Test
    fun arrayList_null_staysNull() {
        assertNull(converter.fromArrayList(null))
        assertNull(converter.fromString(null))
    }

    @Test
    fun memberAssessmentObservations_roundTrips_throughFromAndTo() {
        val original = MemberAssessmentObservations(gravida = "2", parity = "1", weight = "55.5", pregnancyEpisodeId = "episode-1")
        val json = converter.fromMemberAssessmentObservations(original)
        assertEquals(original, converter.toMemberAssessmentObservations(json))
    }

    @Test
    fun memberAssessmentObservations_null_staysNull() {
        assertNull(converter.fromMemberAssessmentObservations(null))
        assertNull(converter.toMemberAssessmentObservations(null))
    }

    @Test
    fun sharedGsonInstance_producesIndependentResults_acrossRepeatedCalls() {
        // Guards against a shared Gson instance accidentally caching or mutating state between
        // calls - each call must still reflect only the value passed to it.
        val first = converter.fromMemberAssessmentObservations(MemberAssessmentObservations(gravida = "1"))
        val second = converter.fromMemberAssessmentObservations(MemberAssessmentObservations(gravida = "2"))
        assertEquals("1", converter.toMemberAssessmentObservations(first)?.gravida)
        assertEquals("2", converter.toMemberAssessmentObservations(second)?.gravida)
    }
}
