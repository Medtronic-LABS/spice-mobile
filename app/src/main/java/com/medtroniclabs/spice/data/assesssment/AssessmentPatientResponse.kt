package com.medtroniclabs.spice.data.assesssment

import com.google.gson.annotations.SerializedName

data class AssessmentPatientResponse(
    @SerializedName("patient_details")
    val patientDetails: PatientDetails?,
    @SerializedName("glucose_log")
    val glucoseLog: GlucoseLogModel?,
    @SerializedName("bp_log")
    val bpLog: BPLogModel?,
    val phq4: PHQ4Model?,
    @SerializedName("confirm_diagnosis")
    val confirmDiagnosis: ArrayList<String>? = null,
    val symptoms: ArrayList<SymptomResponse>? = null,
    @SerializedName("medical_compliances")
    val medicalCompliances: ArrayList<MedicalComplianceResponse>? = null,
    @SerializedName("risk_level")
    val riskLevel: String?,
    @SerializedName("risk_message")
    val riskMessage: String?
)

data class GlucoseLogModel(
    @SerializedName("glucose_value")
    val glucoseValue: Double?,
    @SerializedName("glucose_type")
    val glucoseType: String?,
    @SerializedName("glucose_unit")
    val glucoseUnit: String? = null
)

data class BPLogModel(
    @SerializedName("avg_systolic")
    val avgSystolic: Double,
    @SerializedName("avg_diastolic")
    val avgDiastolic: Double,
    val bmi: Double,
    @SerializedName("cvd_risk_score")
    val cvdRiskScore: Double,
    @SerializedName("cvd_risk_level")
    val cvdRiskLevel: String
)

data class PatientDetails(
    @SerializedName("first_name")
    val firstName: String,
    @SerializedName("last_name")
    val lastName: String,
    val age: Double,
    val gender: String,
    @SerializedName("program_id")
    val programId: Double?,
    @SerializedName("national_id")
    val nationalId: String,
    @SerializedName("site_name")
    val siteName: String
)

data class PHQ4Model(
    @SerializedName("phq4_score")
    val phq4Score: Double,
    @SerializedName("phq4_risk_level")
    val phq4RiskLevel: String
)

data class SymptomResponse(
    @SerializedName("other_symptom")
    val otherSymptom: String? = null,
    val name: String,
    val type: String? = null
)

data class MedicalComplianceResponse(
    val name: String,
    @SerializedName("other_compliance")
    val otherCompliance: String? = null
)