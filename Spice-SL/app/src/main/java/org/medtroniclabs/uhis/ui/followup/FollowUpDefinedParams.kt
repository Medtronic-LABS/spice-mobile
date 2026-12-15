package org.medtroniclabs.uhis.ui.followup

import org.medtroniclabs.uhis.ui.MenuConstants

object FollowUpDefinedParams {
    const val FILTER_TODAY = "Today"
    const val FILTER_TOMORROW = "Tomorrow"
    const val FILTER_CUSTOMIZE = "Customize"

    const val FU_TYPE_HH_VISIT = "HH_VISIT"
    const val FU_TYPE_REFERRED = "REFERRED"
    const val FU_TYPE_MEDICAL_REVIEW = "MEDICAL_REVIEW"

    /** [org.medtroniclabs.uhis.db.entity.FollowUp.patientStatus] of a member reported dead on a call. */
    const val PATIENT_STATUS_DECEASED = "DECEASED"
    const val FU_ENCOUNTER_TYPE_RMNCH = "RMNCH"

    /**
     * Maximum call attempts per follow-up when the backend sends none: the SK/CHCP follow-up
     * screening retry attempts, and the Tele Support max attempts per tab.
     */
    const val DEFAULT_MAX_CALL_ATTEMPTS = 3

    const val WRONG_NUMBER = "WRONG_NUMBER"

    const val FILTER_ANC = MenuConstants.ANC
    const val FILTER_PNC = MenuConstants.PNC_MOTHER
    const val FILTER_NCD = MenuConstants.NCD_MENU_ID
    const val FILTER_CHILD_HEALTH = MenuConstants.CHILDHOOD_VISIT

    const val HIGH_BP = "high bp"
    const val HIGH_BG = "high bg"
    const val BOTH = "both"

    const val CVD_RISK_0_TO_LT_5 = "0_TO_LT_5"
    const val CVD_RISK_5_TO_LT_10 = "5_TO_LT_10"
    const val CVD_RISK_10_TO_LT_20 = "10_TO_LT_20"
    const val CVD_RISK_20_TO_LT_30 = "20_TO_LT_30"
    const val CVD_RISK_30_AND_ABOVE = "30_AND_ABOVE"

    const val RISK_STATUS_HIGH = "HIGH"
    const val RISK_STATUS_LOW = "LOW"
    const val RISK_STATUS_NORMAL = "NORMAL"

    const val DAYS_SINCE_LAST_CALL_EQ_10 = "EQ_10"
    const val DAYS_SINCE_LAST_CALL_GT_10 = "GT_10"
    const val DAYS_SINCE_LAST_CALL_LT_10 = "LT_10"
}
