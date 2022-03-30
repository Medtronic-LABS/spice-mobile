package com.mdtlabs.ncd.data.model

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
    val bmi: String? = null,
    val phq4_score: Int? = null,
    val glucose_value: Double? = null,
    val provisional_diagnosis: ArrayList<String>? = null,
    val is_regular_smoker: Boolean = false,
    val confirm_diagnosis: ArrayList<String>? = null,
    val is_confirm_diagnosis: Boolean = false,
    val height: Double? = null,
    val weight: Double? = null,
    val phq9_score: Int? =null
) : Serializable
