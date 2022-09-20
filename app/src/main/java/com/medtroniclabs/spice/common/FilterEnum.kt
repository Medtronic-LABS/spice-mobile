package com.medtroniclabs.spice.common

enum class FilterEnum(val title: String) {
    TODAY("TODAY"),
    TOMORROW("TOMORROW"),
    RED_RISK("Red Risk"),
    ENROLLED("ENROLLED"),
    NOT_ENROLLED("NOT_ENROLLED"),
    HIGH("High"),
    MODERATE("Moderate"),
    LOW("Low"),
    LAST_ASSESSMENT_DATE("last_assessment_date"),
    NEXT_MEDICAL_REVIEW_DATE("next_medical_review_date"),
    NEXT_BP_ASSESSMENT_DATE("next_bp_assesment_date"),
    IS_RED_RISK_PATIENT("is_red_risk_patient"),
    AVG_SYSTOLIC("avg_systolic"),
    GLUCOSE_VALUE("glucose_value"),
    CVD_RISK_SCORE("cvd_risk_score"),
}