package com.medtroniclabs.spice.data.assesssment

data class AssessmentPatientResponse(
    val patient_details: PatientDetails?,
    val glucose_log: GlucoseLogModel?,
    val bp_log: BPLogModel?,
    val phq4: PHQ4Model?,
    val confirm_diagnosis: ArrayList<String>? = null,
    val symptoms: ArrayList<SymptomResponse>? = null,
    val medical_compliances: ArrayList<MedicalComplianceResponse>? = null,
    val risk_level: String?,
    val risk_message: String?
)

data class GlucoseLogModel(
    val glucose_value: Double?,
    val glucose_type: String?,
    val glucose_unit: String? = null
)

data class BPLogModel(
    val avg_systolic: Double,
    val avg_diastolic: Double,
    val bmi: Double,
    val cvd_risk_score: Double,
    val cvd_risk_level: String
)

data class PatientDetails(
    val first_name: String,
    val last_name: String,
    val age: Double,
    val gender: String,
    val program_id: Double?,
    val national_id: String,
    val site_name: String
)

data class PHQ4Model(
    val phq4_score: Double,
    val phq4_risk_level: String
)

data class SymptomResponse(
    val other_symptom: String? = null,
    val name: String,
    val type: String? = null
)

data class MedicalComplianceResponse(
    val name: String,
    val other_compliance: String? = null
)