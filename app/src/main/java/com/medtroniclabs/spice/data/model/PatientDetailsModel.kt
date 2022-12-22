package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class PatientDetailsModel(
    @SerializedName("id")
    val _id: Long,
    val tenantId: Long? = null,
    val firstName: String? = null,
    val middleName: String? = null,
    val lastName: String? = null,
    val age: Double? = null,
    val gender: String? = null,
    val enrollmentAt: String? = null,
    val programId: Long? = null,
    val nationalId: String? = null,
    val phoneNumber: String? = null,
    val lastAssessmentDate: String? = null,
    val cvdRiskLevel: String? = null,
    val cvdRiskScore: Double? = null,
    val avgSystolic: Double? = null,
    val avgDiastolic: Double? = null,
    val bmi: Double? = null,
    val phq4Score: Int? = null,
    val glucoseValue: Double? = null,
    val glucoseUnit:String?= null,
    val provisionalDiagnosis: ArrayList<String>? = null,
    @SerializedName("regularSmoker")
    val isRegularSmoker: Boolean? = null,
    val confirmDiagnosis: ArrayList<String>? = null,//todo - verify after integration
    val isConfirmDiagnosis: Boolean = false,
    val height: Double? = null,
    val weight: Double? = null,
    val phq9Score: Int? = null,
    val dateOfBirth: String? = null,
    val message: String? = null,
    val assessmentRequired: Boolean? = true,
    val patientTrackId: Long? = null,
    val landmark: String? = null,
    val phoneNumberCategory: String? = null,
    @SerializedName("assessmentDataRequired")
    var isAssessmentDataRequired: Boolean = false,
    @SerializedName("bpLogDetails")
    var bplogDetails: ArrayList<Map<String, Any>>? = null,
    @SerializedName("glucoseLogDetails")
    var glucoselogDetails: Map<String, Any>? = null,
    @SerializedName("prescriberRequired")
    var isPrescriberRequired: Boolean = false,
    @SerializedName("prescriberDTO")
    var prescriberDetails: PrescriberModel? = null,
    @SerializedName("gad7_score")
    val gad7Score: Int? = null,
    @SerializedName("phq9")
    val isPhq9: Boolean = false,
    @SerializedName("gad7")
    val isGad7: Boolean = false,
    @SerializedName("redRiskPatient")
    var isRedRiskPatient: Boolean = false,
    var phq4RiskLevel: String? = null,
    var phq9RiskLevel: String? = null,
    @SerializedName("gad7_risk_level")
    var gad7RiskLevel: String? = null,
    @SerializedName("pregnant")
    var isPregnant: Boolean = false,
    @SerializedName("pregnancy_details")
    var pregnancyDetails: PregnancyDetails? = null,
    var diagnosisComments: String? = null,
    @SerializedName("lifeStyleRequired")
    var isLifestyleRequired: Boolean = false,
    @SerializedName("patientLifestyleDTO")
    var lifestyle: LifestyleModel? = null,
    var screeningLogId: Long? = null,
    var screeningId: Long? = null,
    @SerializedName("patient_id")
    var patientId:Long? = null,
    @SerializedName("isBeforeDiabetesDiagnosis")
    val isDiabetesDiagnosis: Boolean = false,
    @SerializedName("is_htn_diagnosis")
    val isHTNDiagnosis: Boolean = false
) : Serializable

data class PregnancyDetails(
    var lastMenstrualPeriodDate: String? = null,
    var estimatedDeliveryDate: String? = null
): Serializable

data class LifestyleModel(
    var smokingStatus: String? = null,
    var alcoholStatus: String? = null,
    var nutrition: String? = null,
    var physicalActivity: String? = null
): Serializable