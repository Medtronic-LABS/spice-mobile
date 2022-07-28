package com.medtroniclabs.spice.data.model

import java.io.Serializable

data class PatientDetailsModel(
    val _id: String,
    val tenant_id: String? = null,
    val first_name: String? = null,
    val middle_name: String? = null,
    val last_name: String? = null,
    val age: Double? = null,
    val gender: String? = null,
    val enrollment_at: String? = null,
    val program_id: String? = null,
    val national_id: String? = null,
    val phone_number: String? = null,
    val last_assessment_date: String? = null,
    val cvd_risk_level: String? = null,
    val cvd_risk_score: String? = null,
    val avg_systolic: Double? = null,
    val avg_diastolic: Double? = null,
    val bmi: Double? = null,
    val phq4_score: Int? = null,
    val glucose_value: Double? = null,
    val glucose_unit:String?= null,
    val provisional_diagnosis: ArrayList<String>? = null,
    val is_regular_smoker: Boolean? = null,
    val confirm_diagnosis: ArrayList<String>? = null,
    val is_confirm_diagnosis: Boolean = false,
    val height: Double? = null,
    val weight: Double? = null,
    val phq9_score: Int? = null,
    val date_of_birth: String? = null,
    val message: String? = null,
    val assessment_required: Boolean? = true,
    val patient_track_id: String? = null,
    val landmark: String? = null,
    val phone_number_category: String? = null,
    var is_assessment_data_required: Boolean = false,
    var bplog_details: ArrayList<Map<String, Any>>? = null,
    var glucoselog_details: Map<String, Any>? = null,
    var is_prescriber_required: Boolean = false,
    var prescriber_details: PrescriberModel? = null,
    val gad7_score: Int? = null,
    val is_phq9: Boolean = false,
    val is_gad7: Boolean = false,
    var is_red_risk_patient: Boolean = false,
    var phq4_risk_level: String? = null,
    var phq9_risk_level: String? = null,
    var gad7_risk_level: String? = null,
    var is_pregnant: Boolean = false,
    var pregnancy_details: PregnancyDetails? = null,
    var diagnosis_comments: String? = null,
    var is_lifestyle_required: Boolean = false,
    var lifestyle: LifestyleModel? = null,
    var screening_id: String? = null
) : Serializable

data class PregnancyDetails(
    var last_menstrual_period_date: String? = null,
    var estimated_delivery_date: String? = null
): Serializable

data class LifestyleModel(
    var smoking_status: String? = null,
    var alcohol_status: String? = null,
    var nutrition: String? = null,
    var physical_activity: String? = null
): Serializable