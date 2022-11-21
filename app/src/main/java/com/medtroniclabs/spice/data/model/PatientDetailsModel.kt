package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class PatientDetailsModel(
    val _id: String,
    @SerializedName("tenant_id")
    val tenantId: String? = null,
    @SerializedName("first_name")
    val firstName: String? = null,
    @SerializedName("middle_name")
    val middleName: String? = null,
    @SerializedName("last_name")
    val lastName: String? = null,
    val age: Double? = null,
    val gender: String? = null,
    @SerializedName("enrollment_at")
    val enrollmentAt: String? = null,
    @SerializedName("program_id")
    val programId: String? = null,
    @SerializedName("national_id")
    val nationalId: String? = null,
    @SerializedName("phone_number")
    val phoneNumber: String? = null,
    @SerializedName("last_assessment_date")
    val lastAssessmentDate: String? = null,
    @SerializedName("cvd_risk_level")
    val cvdRiskLevel: String? = null,
    @SerializedName("cvd_risk_score")
    val cvdRiskScore: String? = null,
    @SerializedName("avg_systolic")
    val avgSystolic: Double? = null,
    @SerializedName("avg_diastolic")
    val avgDiastolic: Double? = null,
    val bmi: Double? = null,
    @SerializedName("phq4_score")
    val phq4Score: Int? = null,
    @SerializedName("glucose_value")
    val glucoseValue: Double? = null,
    @SerializedName("glucose_unit")
    val glucoseUnit:String?= null,
    @SerializedName("provisional_diagnosis")
    val provisionalDiagnosis: ArrayList<String>? = null,
    @SerializedName("is_regular_smoker")
    val isRegularSmoker: Boolean? = null,
    @SerializedName("confirm_diagnosis")
    val confirmDiagnosis: ArrayList<String>? = null,
    @SerializedName("is_confirm_diagnosis")
    val isConfirmDiagnosis: Boolean = false,
    val height: Double? = null,
    val weight: Double? = null,
    @SerializedName("phq9_score")
    val phq9Score: Int? = null,
    @SerializedName("date_of_birth")
    val dateOfBirth: String? = null,
    val message: String? = null,
    @SerializedName("assessment_required")
    val assessmentRequired: Boolean? = true,
    @SerializedName("patient_track_id")
    val patientTrackId: String? = null,
    val landmark: String? = null,
    @SerializedName("phone_number_category")
    val phoneNumberCategory: String? = null,
    @SerializedName("is_assessment_data_required")
    var isAssessmentDataRequired: Boolean = false,
    @SerializedName("bplog_details")
    var bplogDetails: ArrayList<Map<String, Any>>? = null,
    @SerializedName("glucoselog_details")
    var glucoselogDetails: Map<String, Any>? = null,
    @SerializedName("is_prescriber_required")
    var isPrescriberRequired: Boolean = false,
    @SerializedName("prescriber_details")
    var prescriberDetails: PrescriberModel? = null,
    @SerializedName("gad7_score")
    val gad7Score: Int? = null,
    @SerializedName("is_phq9")
    val isPhq9: Boolean = false,
    @SerializedName("is_gad7")
    val isGad7: Boolean = false,
    @SerializedName("is_red_risk_patient")
    var isRedRiskPatient: Boolean = false,
    @SerializedName("phq4_risk_level")
    var phq4RiskLevel: String? = null,
    @SerializedName("phq9_risk_level")
    var phq9RiskLevel: String? = null,
    @SerializedName("gad7_risk_level")
    var gad7RiskLevel: String? = null,
    @SerializedName("is_pregnant")
    var isPregnant: Boolean = false,
    @SerializedName("pregnancy_details")
    var pregnancyDetails: PregnancyDetails? = null,
    @SerializedName("diagnosis_comments")
    var diagnosisComments: String? = null,
    @SerializedName("is_lifestyle_required")
    var isLifestyleRequired: Boolean = false,
    var lifestyle: LifestyleModel? = null,
    @SerializedName("screening_id")
    var screeningId: String? = null,
    @SerializedName("patient_id")
    var patientId:String? = null,
    @SerializedName("is_diabetes_diagnosis")
    val isDiabetesDiagnosis: Boolean = false,
    @SerializedName("is_htn_diagnosis")
    val isHTNDiagnosis: Boolean = false
) : Serializable

data class PregnancyDetails(
    @SerializedName("last_menstrual_period_date")
    var lastMenstrualPeriodDate: String? = null,
    @SerializedName("estimated_delivery_date")
    var estimatedDeliveryDate: String? = null
): Serializable

data class LifestyleModel(
    @SerializedName("smoking_status")
    var smokingStatus: String? = null,
    @SerializedName("alcohol_status")
    var alcoholStatus: String? = null,
    var nutrition: String? = null,
    @SerializedName("physical_activity")
    var physicalActivity: String? = null
): Serializable