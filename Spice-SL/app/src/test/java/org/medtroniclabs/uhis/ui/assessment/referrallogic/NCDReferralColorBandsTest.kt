package org.medtroniclabs.uhis.ui.assessment.referrallogic

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.medtroniclabs.uhis.common.RiskBands

/**
 * UHIS-3413: with the default thresholds the NCD referral colour is what it was before the thresholds became data, for
 * a grid of readings; a server value moves the colour at its boundary; an invalid server value is ignored.
 */
class NCDReferralColorBandsTest {
    @After
    fun reset() = RiskBands.clear()

    private fun same(
        input: NCDReferralColorEvaluator.Input,
        label: String,
    ) {
        val legacy = LegacyNCDReferralColorEvaluator.evaluate(input.toLegacy())
        val now = NCDReferralColorEvaluator.evaluate(input)
        assertEquals(label, legacy.riskLevel.name, now.riskLevel.name)
        assertEquals(label, legacy.yellowPriority?.name, now.yellowPriority?.name)
        assertEquals(label, legacy.colorHex, now.colorHex)
    }

    private fun NCDReferralColorEvaluator.Input.toLegacy() =
        LegacyNCDReferralColorEvaluator.Input(systolic, diastolic, glucoseUnit, glucoseType, glucoseValue, hasSymptoms)

    @Test
    fun bloodPressureWithTheDefaultsIsTheOldColourForEveryReadingInAGrid() {
        for (symptoms in listOf(false, true)) {
            for (sys in 60..210) {
                for (dia in 40..130) {
                    same(NCDReferralColorEvaluator.Input(systolic = sys, diastolic = dia, hasSymptoms = symptoms), "$sys/$dia $symptoms")
                }
            }
        }
    }

    @Test
    fun glucoseWithTheDefaultsIsTheOldColourForEveryReadingInAGrid() {
        for (symptoms in listOf(false, true)) {
            for (unit in listOf("mmol/L", "mg/dL")) {
                for (type in listOf("fbs", "rbs", null)) {
                    for (tenths in 5..600) {
                        val value = if (unit == "mg/dL") tenths * 1.8 else tenths / 10.0
                        same(
                            NCDReferralColorEvaluator.Input(glucoseUnit = unit, glucoseType = type, glucoseValue = value, hasSymptoms = symptoms),
                            "$unit $type $value $symptoms",
                        )
                    }
                }
            }
        }
    }

    @Test
    fun bloodPressureAndGlucoseTogetherKeepTheHigherSeverity() {
        same(NCDReferralColorEvaluator.Input(systolic = 150, diastolic = 95, glucoseValue = 15.0, glucoseType = "rbs", glucoseUnit = "mmol/L"), "both")
        same(NCDReferralColorEvaluator.Input(systolic = 120, diastolic = 80, glucoseValue = 5.0, glucoseType = "fbs", glucoseUnit = "mmol/L"), "normal")
    }

    @Test
    fun aServerBloodPressureThresholdMovesTheColourAtItsBoundary() {
        val reading = NCDReferralColorEvaluator.Input(systolic = 135, diastolic = 80)
        assertEquals(NCDReferralColorEvaluator.RiskLevel.GREEN, NCDReferralColorEvaluator.evaluate(reading).riskLevel)

        RiskBands.refresh("""{"bloodPressure":{"raisedSystolic":130}}""")

        assertEquals(NCDReferralColorEvaluator.RiskLevel.YELLOW, NCDReferralColorEvaluator.evaluate(reading).riskLevel)
        assertEquals(NCDReferralColorEvaluator.YellowPriority.LOWER, NCDReferralColorEvaluator.evaluate(reading).yellowPriority)
    }

    @Test
    fun aServerGlucoseThresholdMovesTheColourAtItsBoundary() {
        val reading = NCDReferralColorEvaluator.Input(glucoseValue = 28.0, glucoseType = "rbs", glucoseUnit = "mmol/L")
        assertEquals(NCDReferralColorEvaluator.RiskLevel.RED, NCDReferralColorEvaluator.evaluate(reading).riskLevel)

        RiskBands.refresh("""{"glucose":{"highAbove":30.0}}""")

        assertEquals(NCDReferralColorEvaluator.RiskLevel.ORANGE, NCDReferralColorEvaluator.evaluate(reading).riskLevel)
    }

    @Test
    fun anInvalidServerValueIsIgnoredSoTheDefaultsApply() {
        RiskBands.refresh("""{"bloodPressure":{"crisisSystolic":100}}""") // below the high one: out of order

        same(NCDReferralColorEvaluator.Input(systolic = 170, diastolic = 95), "170/95 with a bad server value")
        same(NCDReferralColorEvaluator.Input(systolic = 185, diastolic = 95), "185/95 with a bad server value")
    }
}
