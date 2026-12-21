package org.medtroniclabs.uhis.ui.assessment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.formgeneration.model.BPModel
import org.medtroniclabs.uhis.mappingkey.Screening
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.BP_LOG_DETAILS
import org.medtroniclabs.uhis.ui.assessment.referrallogic.ReferralResultGenerator
import org.medtroniclabs.uhis.ui.assessment.utils.AssessmentUtil

class NcdHighRiskHighlightTest {
    private val generator = ReferralResultGenerator()

    private fun bpMap(vararg readings: BPModel): HashMap<String, Any> = hashMapOf(BP_LOG_DETAILS to arrayListOf(*readings))

    private fun glucoseMap(
        value: Any?,
        type: String? = null,
        unit: String? = null,
    ): HashMap<String, Any> {
        val map = HashMap<String, Any>()
        value?.let { map[Screening.BloodGlucoseID] = it }
        type?.let { map[Screening.Glucose_Type] = it }
        unit?.let { map[Screening.GlucoseUnit] = it }
        return map
    }

    // ---- BP threshold ----

    @Test
    fun bp_belowThreshold_isNotHighRisk() {
        assertFalse(generator.isBpReferralRequired(Pair(139, 89)))
    }

    @Test
    fun bp_systolicAtThreshold_isHighRisk() {
        assertTrue(generator.isBpReferralRequired(Pair(140, 80)))
    }

    @Test
    fun bp_diastolicAtThreshold_isHighRisk() {
        assertTrue(generator.isBpReferralRequired(Pair(120, 90)))
    }

    @Test
    fun bp_zeroResult_isNotHighRisk() {
        assertFalse(generator.isBpReferralRequired(Pair(0, 0)))
    }

    // ---- Per-field BP highlight ----

    @Test
    fun systolic_perReading_threshold() {
        assertTrue(generator.isSystolicHigh(141.0))
        assertTrue(generator.isSystolicHigh(140.0))
        assertFalse(generator.isSystolicHigh(136.0))
        assertFalse(generator.isSystolicHigh(null))
    }

    @Test
    fun diastolic_perReading_threshold() {
        assertTrue(generator.isDiastolicHigh(118.0))
        assertTrue(generator.isDiastolicHigh(90.0))
        assertFalse(generator.isDiastolicHigh(85.0))
        assertFalse(generator.isDiastolicHigh(null))
    }

    // ---- BP live average ----

    @Test
    fun peekBp_noReadings_returnsZero() {
        assertEquals(Pair(0, 0), AssessmentUtil.peekAverageBloodPressure(HashMap()))
    }

    @Test
    fun peekBp_averagesValidReadingsOnly() {
        val map = bpMap(
            BPModel(systolic = 150.0, diastolic = 90.0),
            BPModel(systolic = 130.0, diastolic = 80.0),
            BPModel(systolic = null, diastolic = null),
        )
        assertEquals(Pair(140, 85), AssessmentUtil.peekAverageBloodPressure(map))
    }

    @Test
    fun peekBp_ignoresReadingMissingDiastolic() {
        val map = bpMap(BPModel(systolic = 160.0, diastolic = null))
        assertEquals(Pair(0, 0), AssessmentUtil.peekAverageBloodPressure(map))
    }

    @Test
    fun peekBp_doesNotMutateMap() {
        val map = bpMap(BPModel(systolic = 150.0, diastolic = 95.0))
        AssessmentUtil.peekAverageBloodPressure(map)
        assertEquals(setOf(BP_LOG_DETAILS), map.keys)
    }

    @Test
    fun bp_liveAverageDrivesHighRisk_andClears() {
        val high = AssessmentUtil.peekAverageBloodPressure(bpMap(BPModel(systolic = 150.0, diastolic = 85.0)))
        assertTrue(generator.isBpReferralRequired(high))
        val normal = AssessmentUtil.peekAverageBloodPressure(bpMap(BPModel(systolic = 120.0, diastolic = 80.0)))
        assertFalse(generator.isBpReferralRequired(normal))
    }

    @Test
    fun peekBp_roundsHalfUp_likeSummary() {
        val map = bpMap(
            BPModel(systolic = 150.0, diastolic = 95.0),
            BPModel(systolic = 120.0, diastolic = 80.0),
        )
        // 135.0 / 87.5 -> 135 / 88
        assertEquals(Pair(135, 88), AssessmentUtil.peekAverageBloodPressure(map))
    }

    @Test
    fun averageBp_readingOneHigh_thenReadingTwoNormal_clearsHighRisk() {
        val readingOne = BPModel(systolic = 150.0, diastolic = 95.0)
        val oneReading = AssessmentUtil.peekAverageBloodPressure(bpMap(readingOne))
        assertEquals(Pair(150, 95), oneReading)
        assertTrue(generator.isBpReferralRequired(oneReading))

        val bothReadings = AssessmentUtil.peekAverageBloodPressure(
            bpMap(readingOne, BPModel(systolic = 120.0, diastolic = 80.0)),
        )
        assertFalse(generator.isBpReferralRequired(bothReadings))
    }

    @Test
    fun averageBp_onlyHighColumnIsFlagged() {
        val (sys, dia) = AssessmentUtil.peekAverageBloodPressure(
            bpMap(BPModel(systolic = 150.0, diastolic = 88.0), BPModel(systolic = 140.0, diastolic = 86.0)),
        )
        assertTrue(generator.isSystolicHigh(sys.toDouble()))
        assertFalse(generator.isDiastolicHigh(dia.toDouble()))
    }

    // ---- Glucose live read ----

    @Test
    fun peekGlucose_noValue_returnsNulls() {
        assertEquals(Triple(null, null, null), AssessmentUtil.peekGlucose(HashMap()))
    }

    @Test
    fun peekGlucose_zeroValue_returnsNulls() {
        assertEquals(Triple(null, null, null), AssessmentUtil.peekGlucose(glucoseMap(0.0)))
    }

    @Test
    fun peekGlucose_defaultsToMmolAndFbs() {
        assertEquals(
            Triple(AssessmentDefinedParams.MMOLL, AssessmentDefinedParams.FBS, 7.5),
            AssessmentUtil.peekGlucose(glucoseMap(7.5)),
        )
    }

    @Test
    fun peekGlucose_readsUnitAndType() {
        val result = AssessmentUtil.peekGlucose(glucoseMap("150", "rbs", AssessmentDefinedParams.MGDL))
        assertEquals(Triple(AssessmentDefinedParams.MGDL, "rbs", 150.0), result)
    }

    // ---- Glucose threshold (first visit) ----

    @Test
    fun bg_noValue_isNotHighRisk() {
        assertFalse(generator.isBloodGlucoseReferralRequired(Triple(null, null, null), false))
    }

    @Test
    fun bg_mmolFbs_atAndBelowThreshold() {
        assertTrue(generator.isBloodGlucoseReferralRequired(Triple("mmol/L", "fbs", 7.0), false))
        assertFalse(generator.isBloodGlucoseReferralRequired(Triple("mmol/L", "fbs", 6.9), false))
    }

    @Test
    fun bg_mmolRbs_atAndBelowThreshold() {
        assertTrue(generator.isBloodGlucoseReferralRequired(Triple("mmol/L", "rbs", 11.1), false))
        assertFalse(generator.isBloodGlucoseReferralRequired(Triple("mmol/L", "rbs", 11.0), false))
    }

    @Test
    fun bg_mgdlFbs_atAndBelowThreshold() {
        assertTrue(generator.isBloodGlucoseReferralRequired(Triple("mg/dL", "fbs", 110.0), false))
        assertFalse(generator.isBloodGlucoseReferralRequired(Triple("mg/dL", "fbs", 109.0), false))
    }

    @Test
    fun bg_mgdlRbs_atAndBelowThreshold() {
        assertTrue(generator.isBloodGlucoseReferralRequired(Triple("mg/dL", "rbs", 140.0), false))
        assertFalse(generator.isBloodGlucoseReferralRequired(Triple("mg/dL", "rbs", 139.0), false))
    }

    @Test
    fun bp_and_bg_evaluatedIndependently() {
        val bpHigh = generator.isBpReferralRequired(Pair(150, 95))
        val bgHigh = generator.isBloodGlucoseReferralRequired(Triple("mmol/L", "fbs", 8.0), false)
        assertTrue(bpHigh && bgHigh)
        assertNull(AssessmentUtil.peekGlucose(HashMap()).third)
    }
}
