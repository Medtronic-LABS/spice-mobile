package org.medtroniclabs.uhis.ui.assessment.statuslogic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams

class AssessmentStatusGeneratorNcdEyeCareTest {
    private fun ncdStatuses(eyeCare: Map<String, Any>?): List<String> {
        val ncd = hashMapOf<String, Any>()
        eyeCare?.let { ncd[AssessmentDefinedParams.EYE_CARE] = it }
        val map = hashMapOf<String, Any>(MenuConstants.NCD_MENU_ID to ncd)
        return AssessmentStatusGenerator.evaluateStatus(map, memberDetails = null).orEmpty()
    }

    @Test
    fun noProblemAnswer_marksEyeCareProvided_withoutNoEyeProblemTag() {
        val statuses = ncdStatuses(
            mapOf(AssessmentDefinedParams.EYE_DISEASE to listOf(AssessmentDefinedParams.EYE_PROBLEM_NONE)),
        )
        assertTrue(AssessmentStatus.EYE_CARE_PROVIDED.name in statuses)
        assertFalse(AssessmentStatus.EYE_CARE_NOT_PROVIDED.name in statuses)
        assertFalse(AssessmentStatus.NO_EYE_PROBLEM.name in statuses)
    }

    @Test
    fun eyeProblemAnswer_keepsProblemTag_andMarksEyeCareProvided() {
        val statuses = ncdStatuses(
            mapOf(AssessmentDefinedParams.EYE_DISEASE to listOf(AssessmentDefinedParams.EYE_PROBLEM_PRESBYOPIA)),
        )
        assertTrue(AssessmentStatus.PRESBYOPIA.name in statuses)
        assertTrue(AssessmentStatus.EYE_CARE_PROVIDED.name in statuses)
    }

    @Test
    fun answerAsIdMap_marksEyeCareProvided() {
        val statuses = ncdStatuses(
            mapOf(
                AssessmentDefinedParams.EYE_DISEASE to listOf(mapOf(DefinedParams.ID to AssessmentDefinedParams.EYE_PROBLEM_NONE)),
            ),
        )
        assertTrue(AssessmentStatus.EYE_CARE_PROVIDED.name in statuses)
    }

    @Test
    fun eyeTestOutcomeAnswer_marksEyeCareProvided() {
        val statuses = ncdStatuses(
            mapOf(AssessmentDefinedParams.EYE_TEST_OUTCOME to AssessmentDefinedParams.EYE_PROBLEM_NONE),
        )
        assertTrue(AssessmentStatus.EYE_CARE_PROVIDED.name in statuses)
    }

    @Test
    fun noEyeCareSection_marksEyeCareNotProvided() {
        val statuses = ncdStatuses(eyeCare = null)
        assertTrue(AssessmentStatus.EYE_CARE_NOT_PROVIDED.name in statuses)
        assertFalse(AssessmentStatus.EYE_CARE_PROVIDED.name in statuses)
    }

    @Test
    fun eyeCareSectionWithoutEyeAnswer_marksEyeCareNotProvided() {
        val statuses = ncdStatuses(mapOf(AssessmentDefinedParams.GLASS_POWER to "+1.5"))
        assertTrue(AssessmentStatus.EYE_CARE_NOT_PROVIDED.name in statuses)
    }
}
