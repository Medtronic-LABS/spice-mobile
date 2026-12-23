package org.medtroniclabs.uhis.common

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** UHIS-3413: what the app makes of the server's riskBands, and what it does without them. */
class RiskBandsTest {
    @After
    fun reset() = RiskBands.clear()

    @Test
    fun withoutAnythingFromTheServerEveryThresholdIsTheOldNumber() {
        assertEquals(180, RiskBands.bp("crisisSystolic"))
        assertEquals(110, RiskBands.bp("crisisDiastolic"))
        assertEquals(90, RiskBands.bp("hypotensionSystolic"))
        assertEquals(140, RiskBands.bp("raisedSystolic"))
        assertEquals(3.9, RiskBands.glucose("hypoglycemia"), 0.0)
        assertEquals(27.8, RiskBands.glucose("highAbove"), 0.0)
        assertEquals(7.0, RiskBands.glucose("appFbsRaisedFrom"), 0.0)
        assertEquals(4.5, RiskBands.glucose("appLowBandTo"), 0.0)
    }

    @Test
    fun aValidSetReplacesOnlyWhatItCarries() {
        RiskBands.refresh("""{"bloodPressure":{"raisedSystolic":130,"raisedDiastolic":85}}""")

        assertEquals(130, RiskBands.bp("raisedSystolic"))
        assertEquals(85, RiskBands.bp("raisedDiastolic"))
        assertEquals(180, RiskBands.bp("crisisSystolic"))
        assertEquals(27.8, RiskBands.glucose("highAbove"), 0.0)
    }

    @Test
    fun anInvalidDomainIsIgnoredAsAWholeAndTheOtherDomainStillApplies() {
        RiskBands.refresh("""{"bloodPressure":{"raisedSystolic":200},"glucose":{"highAbove":30.0}}""")

        assertEquals(140, RiskBands.bp("raisedSystolic")) // 200 is above the high one: the whole domain is ignored
        assertEquals(30.0, RiskBands.glucose("highAbove"), 0.0)
    }

    @Test
    fun unknownKeysTextAndBadJsonAreIgnored() {
        assertTrue(RiskBands.parse("""{"bloodPressure":{"phq9":5}}""").isEmpty())
        assertTrue(RiskBands.parse("""{"bloodPressure":{"raisedSystolic":"130"}}""").isEmpty())
        assertTrue(RiskBands.parse("not json").isEmpty())
        assertTrue(RiskBands.parse(null).isEmpty())
        assertTrue(RiskBands.parse("").isEmpty())
        assertTrue(RiskBands.parse("""{"mentalHealth":{"phq9":5}}""").isEmpty())
    }

    @Test
    fun clearingGoesBackToTheDefaults() {
        RiskBands.refresh("""{"bloodPressure":{"raisedSystolic":130}}""")
        RiskBands.clear()

        assertEquals(140, RiskBands.bp("raisedSystolic"))
    }
}
