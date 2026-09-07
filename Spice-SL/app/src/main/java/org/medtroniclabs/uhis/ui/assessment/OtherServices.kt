package org.medtroniclabs.uhis.ui.assessment

import android.content.Context
import androidx.annotation.StringRes
import org.medtroniclabs.uhis.R

/**
 * Field IDs and constants for the Other Services screening workflow (PRD v1.1).
 */
object OtherServices {
    const val SCREENING_SECTION = "screeningQuestions"

    const val Q1_FEVER = "osQ1Fever"
    const val Q2_DIARRHEA = "osQ2Diarrhea"
    const val Q3_HEADACHE_FEVER = "osQ3HeadacheFever"
    const val Q4_BLISTERS_RASHES = "osQ4BlistersRashes"
    const val Q5_COUGH = "osQ5Cough"
    const val Q6_CHEST_WALL = "osQ6ChestWall"
    const val Q7_RAPID_BREATHING = "osQ7RapidBreathing"
    const val Q8_CONVULSIONS = "osQ8Convulsions"
    const val Q9_ITCHING = "osQ9Itching"
    const val Q10_COUGH_TWO_WEEKS = "osQ10CoughTwoWeeks"
    const val Q11_WEIGHT_LOSS = "osQ11WeightLoss"
    const val Q12_AFTERNOON_FEVER = "osQ12AfternoonFever"
    const val Q13_EYE_PROBLEM = "osQ13EyeProblem"
    const val Q14_OTHERS = "osQ14Others"
    const val Q14_OTHERS_DESCRIPTION = "osQ14OthersDescription"

    const val MATCHED_LOGIC_IDS = "matchedLogicIds"
    const val FACILITY_OPTIONS = "facilityOptions"
    const val SK_FACING_MESSAGE = "skFacingMessage"
    const val SERVICE_HISTORY_REASON = "serviceHistoryReason"
    const val SELECTED_FACILITY_TYPE = "selectedFacilityType"

    const val LOGIC_L1 = "L1"
    const val LOGIC_L2 = "L2"
    const val LOGIC_L3 = "L3"
    const val LOGIC_L4 = "L4"
    const val LOGIC_L5 = "L5"
    const val LOGIC_L6 = "L6"
    const val LOGIC_L7 = "L7"
    const val LOGIC_L8 = "L8"

    const val FACILITY_TB_DIAGNOSTIC = "TB Diagnostic Center"
    const val FACILITY_UPAZILA = "Upazila Health Complex"
    const val FACILITY_DISTRICT = "District Hospital"
    const val FACILITY_PHYSICIAN = "Physician"
    const val FACILITY_COMMUNITY_CLINIC = "Community Clinic"
    const val FACILITY_UHFWC = "UHFWC"
    const val FACILITY_PSP_CAMP = "PSP Camp"

    val QUESTION_FIELD_IDS =
        listOf(
            Q1_FEVER,
            Q2_DIARRHEA,
            Q3_HEADACHE_FEVER,
            Q4_BLISTERS_RASHES,
            Q5_COUGH,
            Q6_CHEST_WALL,
            Q7_RAPID_BREATHING,
            Q8_CONVULSIONS,
            Q9_ITCHING,
            Q10_COUGH_TWO_WEEKS,
            Q11_WEIGHT_LOSS,
            Q12_AFTERNOON_FEVER,
            Q13_EYE_PROBLEM,
            Q14_OTHERS,
        )

    fun notReferredMessage(context: Context? = null): String = context?.getString(R.string.not_referred) ?: "Not Referred"

    fun tbReferralMessage(context: Context? = null): String =
        context?.getString(R.string.os_refer_tb)
            ?: "Refer to UHC/TB Diagnostic Center for TB evaluation."

    fun genericReferralMessage(context: Context? = null): String =
        context?.getString(R.string.referred_for_further_assessment)
            ?: "Referred for Further Assessment"

    fun facilityDisplayName(
        facilityKey: String,
        context: Context? = null,
    ): String = facilityStringResId(facilityKey)?.let { context?.getString(it) } ?: facilityKey

    @StringRes
    fun reasonStringResId(questionId: String): Int? =
        when (questionId) {
            Q1_FEVER -> R.string.os_history_reason_q1_fever
            Q2_DIARRHEA -> R.string.os_history_reason_q2_diarrhea
            Q3_HEADACHE_FEVER -> R.string.os_history_reason_q3_headache_fever
            Q4_BLISTERS_RASHES -> R.string.os_history_reason_q4_blisters_rashes
            Q5_COUGH -> R.string.os_history_reason_q5_cough
            Q6_CHEST_WALL -> R.string.os_history_reason_q6_chest_wall
            Q7_RAPID_BREATHING -> R.string.os_history_reason_q7_rapid_breathing
            Q8_CONVULSIONS -> R.string.os_history_reason_q8_convulsions
            Q9_ITCHING -> R.string.os_history_reason_q9_itching
            Q10_COUGH_TWO_WEEKS -> R.string.os_history_reason_q10_cough_two_weeks
            Q11_WEIGHT_LOSS -> R.string.os_history_reason_q11_weight_loss
            Q12_AFTERNOON_FEVER -> R.string.os_history_reason_q12_afternoon_fever
            Q13_EYE_PROBLEM -> R.string.os_history_reason_q13_eye_problem
            else -> null
        }

    @StringRes
    fun facilityStringResId(facilityKey: String): Int? =
        when (facilityKey) {
            FACILITY_TB_DIAGNOSTIC -> R.string.os_facility_tb_diagnostic
            FACILITY_UPAZILA -> R.string.upazilla_health_complex
            FACILITY_DISTRICT -> R.string.os_facility_district_hospital
            FACILITY_PHYSICIAN -> R.string.physician
            FACILITY_COMMUNITY_CLINIC -> R.string.community_clinic
            FACILITY_UHFWC -> R.string.os_facility_uhfwc
            FACILITY_PSP_CAMP -> R.string.os_facility_psp_camp
            else -> null
        }
}
