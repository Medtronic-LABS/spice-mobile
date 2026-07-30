package org.medtroniclabs.uhis.ui.assessment.referrallogic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.db.entity.PregnancyDetail
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ANCAssessmentEvaluatorTest {
    @Test
    fun testEvaluateAncWeightStatus_visitLessThanTwo_ReturnsNull() {
        val result = ANCAssessmentEvaluator.evaluateAncWeightStatus(
            value = 70.0,
            ancVisitNumber = 1,
            pregnancyDetail = null,
        )
        assertNull(result)
    }

    @Test
    fun testEvaluateAncWeightStatus_MissingData_ReturnsNull() {
        assertNull(
            ANCAssessmentEvaluator.evaluateAncWeightStatus(
                value = null,
                ancVisitNumber = 2,
                pregnancyDetail = PregnancyDetail(householdMemberLocalId = 1L),
                gestationalAgeWeeks = 10.0,
            ),
        )

        val detailWithoutPreviousWeight = PregnancyDetail(householdMemberLocalId = 1L, ancWeight = null)
        assertNull(
            ANCAssessmentEvaluator.evaluateAncWeightStatus(
                value = 70.0,
                ancVisitNumber = 2,
                pregnancyDetail = detailWithoutPreviousWeight,
                gestationalAgeWeeks = 10.0,
            ),
        )

        val detailWithoutVisitDate = PregnancyDetail(
            householdMemberLocalId = 1L,
            ancWeight = 60.0,
            ancVisitDate = null,
        )
        assertNull(
            ANCAssessmentEvaluator.evaluateAncWeightStatus(
                value = 70.0,
                ancVisitNumber = 2,
                pregnancyDetail = detailWithoutVisitDate,
                gestationalAgeWeeks = 10.0,
            ),
        )
    }

    @Test
    fun testEvaluateAncWeightStatus_Segmented_4wTo30w_InRange() {
        // Interval = 26 weeks = 182 days
        // Expected Min = (8w * 0.125) + (12w * 0.25) + (6w * 0.375) = 1.0 + 3.0 + 2.25 = 6.25 kg
        // Expected Max = 26w * 0.5 = 13.0 kg
        val detail = pregnancyDetail(60.0, 182)

        // Gain exactly 6.25
        assertNull(
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 66.25,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 30.0,
                )?.first,
        )

        // Gain exactly 13.0
        assertNull(
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 73.0,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 30.0,
                )?.first,
        )
    }

    @Test
    fun testEvaluateAncWeightStatus_Segmented_4wTo30w_OutRange() {
        val detail = pregnancyDetail(60.0, 182)

        // Gain 6.24 (Less than 6.25)
        assertEquals(
            AssessmentDefinedParams.STATUS_WEIGHT_GAIN_LESS,
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 66.24,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 30.0,
                )?.first,
        )

        // Gain 13.01 (More than 13.0)
        assertEquals(
            AssessmentDefinedParams.STATUS_WEIGHT_GAIN_MORE,
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 73.01,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 30.0,
                )?.first,
        )
    }

    @Test
    fun testEvaluateAncWeightStatus_Trimester1_FullMonth() {
        val detail = pregnancyDetail(60.0, 28) // 4 weeks

        // Min = 4 * 0.125 = 0.5. Max = 4 * 0.5 = 2.0
        assertNull(
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 60.5,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 12.0,
                )?.first,
        )

        assertEquals(
            AssessmentDefinedParams.STATUS_WEIGHT_GAIN_LESS,
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 60.49,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 12.0,
                )?.first,
        )
    }

    @Test
    fun testEvaluateAncWeightStatus_Trimester2_FullMonth() {
        val detail = pregnancyDetail(60.0, 28) // 4 weeks

        // At current 20w, last visit was at 16w. Both in T2.
        // Min = 4 * 0.25 = 1.0. Max = 4 * 0.5 = 2.0
        assertNull(
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 61.0,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 20.0,
                )?.first,
        )
    }

    @Test
    fun testEvaluateAncWeightStatus_Trimester3_FullMonth() {
        val detail = pregnancyDetail(60.0, 28) // 4 weeks

        // At current 32w, last visit was at 28w. Both in T3.
        // Min = 4 * 0.375 = 1.5. Max = 4 * 0.5 = 2.0
        assertNull(
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 61.5,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 32.0,
                )?.first,
        )
    }

    @Test
    fun testEvaluateAncWeightStatus_Segmented_3wTo12w_InRange() {
        // Interval = 9 weeks = 63 days
        // Expected Min = 9w * 0.125 = 1.125 kg
        // Expected Max = 9w * 0.5 = 4.5 kg
        val detail = pregnancyDetail(60.0, 63)

        // Gain exactly 1.125
        assertNull(
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 61.125,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 12.0,
                )?.first,
        )

        // Gain 1.124 (Less)
        assertEquals(
            AssessmentDefinedParams.STATUS_WEIGHT_GAIN_LESS,
            ANCAssessmentEvaluator
                .evaluateAncWeightStatus(
                    value = 61.124,
                    ancVisitNumber = 2,
                    pregnancyDetail = detail,
                    gestationalAgeWeeks = 12.0,
                )?.first,
        )
    }

    private fun pregnancyDetail(
        previousWeight: Double,
        daysAgo: Long,
    ): PregnancyDetail =
        PregnancyDetail(
            householdMemberLocalId = 1L,
            ancWeight = previousWeight,
            ancVisitDate = getFormattedDate(daysAgo),
        )

    private fun getFormattedDate(daysAgo: Long): String {
        val date = LocalDate.now().minusDays(daysAgo).atStartOfDay(ZoneId.systemDefault())
        return date.format(DateTimeFormatter.ofPattern(DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ))
    }
}
