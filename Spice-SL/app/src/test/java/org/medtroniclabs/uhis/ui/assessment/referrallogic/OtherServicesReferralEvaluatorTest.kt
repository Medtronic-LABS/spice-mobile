package org.medtroniclabs.uhis.ui.assessment.referrallogic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.ui.assessment.OtherServices
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralStatus

class OtherServicesReferralEvaluatorTest {
    private val evaluator = OtherServicesReferralEvaluator()

    @Test
    fun noYesAnswers_returnsNotReferred() {
        val map = allNoAnswers()

        val result = evaluator.evaluate(map)

        assertEquals(null, result.referralStatus)
        assertEquals(OtherServices.notReferredMessage(), result.skFacingMessage)
        assertEquals(OtherServices.notReferredMessage(), result.serviceHistoryReason)
        assertTrue(result.matchedLogicIds.isEmpty())
        assertTrue(result.facilityOptions.isEmpty())
    }

    @Test
    fun tbLogic_matchesTbMessageAndFacilities() {
        val map = allNoAnswers().apply {
            this[OtherServices.Q10_COUGH_TWO_WEEKS] = "yes"
        }

        val result = evaluator.evaluate(map)

        assertEquals(ReferralStatus.Referred.name, result.referralStatus)
        assertEquals(OtherServices.tbReferralMessage(), result.skFacingMessage)
        assertTrue(result.matchedLogicIds.contains(OtherServices.LOGIC_L1))
        assertEquals(
            listOf(OtherServices.FACILITY_TB_DIAGNOSTIC, OtherServices.FACILITY_UPAZILA),
            result.facilityOptions,
        )
    }

    @Test
    fun nonTbReferral_usesGenericMessage() {
        val map = allNoAnswers().apply {
            this[OtherServices.Q13_EYE_PROBLEM] = "yes"
        }

        val result = evaluator.evaluate(map)

        assertEquals(OtherServices.genericReferralMessage(), result.skFacingMessage)
        assertTrue(result.matchedLogicIds.contains(OtherServices.LOGIC_L8))
    }

    @Test
    fun multipleMatches_deduplicatesFacilitiesAndPrioritizesTbMessage() {
        val map = allNoAnswers().apply {
            this[OtherServices.Q10_COUGH_TWO_WEEKS] = "yes"
            this[OtherServices.Q13_EYE_PROBLEM] = "yes"
        }

        val result = evaluator.evaluate(map)

        assertEquals(OtherServices.tbReferralMessage(), result.skFacingMessage)
        assertTrue(result.matchedLogicIds.contains(OtherServices.LOGIC_L1))
        assertTrue(result.matchedLogicIds.contains(OtherServices.LOGIC_L8))
        assertEquals(1, result.facilityOptions.count { it == OtherServices.FACILITY_UPAZILA })
    }

    @Test
    fun serviceHistory_listsPlainLanguageReasonsForYesAnswers() {
        val map = allNoAnswers().apply {
            this[OtherServices.Q2_DIARRHEA] = "yes"
            this[OtherServices.Q13_EYE_PROBLEM] = "yes"
        }

        val result = evaluator.evaluate(map)

        assertEquals(ReferralStatus.Referred.name, result.referralStatus)
        assertTrue(result.matchedLogicIds.contains(OtherServices.LOGIC_L5))
        assertTrue(result.matchedLogicIds.contains(OtherServices.LOGIC_L8))
    }

    private fun allNoAnswers(): HashMap<String, Any> =
        hashMapOf<String, Any>().apply {
            OtherServices.QUESTION_FIELD_IDS.forEach { put(it, "no") }
        }
}
