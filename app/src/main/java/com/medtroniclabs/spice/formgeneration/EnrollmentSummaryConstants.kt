package com.medtroniclabs.spice.formgeneration

object EnrollmentSummaryConstants {
    val enrollmentSummaryBioDataIds = arrayOf(
        "date_of_enrollment",
        "name",
        "gender",
        "age",
        "program_id",
        "national_id",
        "phone_number",
        "facility_name"
    )

    val enrollmentSummaryResultIds = arrayOf(
        "diagnosis",
        "cvd_risk_level",
        "average_bp",
        "blood_glucose_rbs",
        "bmi",
        "phq4_score"
    )
    val enrollmentTreatmentPlanIds = arrayOf(
        "medical_review_frequency",
        "bp_check_frequency",
        "target_bp",
        "bg_check_frequency",
        "mental_health_check_frequency",
        "hba1c_check_frequency",
        "diabetic_foot_check_frequency",
        "antenatal_frequency"
    )
}