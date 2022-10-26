package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SearchResponse(
    val country: String? = null,
    val county: String? = null,
    @SerializedName("sub_county")
    val subCounty: String? = null,
    val site: String? = null,
    @SerializedName("first_name")
    val firstName: String? = null,
    @SerializedName("middle_name")
    val middleName: String? = null,
    @SerializedName("last_name")
    val lastName: String? = null,
    @SerializedName("national_id")
    val nationalId: String? = null,
    @SerializedName("program_id")
    val programId: String? = null,
    @SerializedName("phone_number")
    val phoneNumber: String? = null,
    @SerializedName("phone_number_category")
    val phoneNumberCategory: String? = null,
    val gender: String? = null,
    @SerializedName("date_of_birth")
    val dateOfBirth: String? = null,
    val age: Double? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val landmark: String? = null,
    @SerializedName("is_regular_smoker")
    val isRegularSmoker: Boolean? = null,
    val message: String? = null,
    val _id: String? = null,
    @SerializedName("assessment_required")
    val assessmentRequired: Boolean? = true,
    @SerializedName("patient_track_id")
    val patientTrackId: String? = null,
    @SerializedName("is_confirm_diagnosis")
    val isConfirmDiagnosis: Boolean? = false,
    @SerializedName("is_initial_review")
    val isInitialReview: Boolean = false,
    @SerializedName("patient_status")
    val patientStatus: String? = null,
    @SerializedName("is_red_risk_patient")
    val isRedRiskPatient: Boolean = false,
    @SerializedName("screening_id")
    val screeningId: String? = null,
    @SerializedName("patient_id")
    val patientId:String
)
