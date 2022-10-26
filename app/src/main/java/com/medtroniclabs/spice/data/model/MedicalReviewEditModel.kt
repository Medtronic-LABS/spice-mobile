package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class MedicalReviewEditModel(
    @SerializedName("initial_medical_review")
    var initialMedicalReview: InitialEncounterRequest? = null,
    @SerializedName("continuous_medical_review")
    var continuousMedicalReview: CreateContinuousMedicalRequest? = null,
    @SerializedName("patient_track_id")
    var patientTrackId: String? = null,
    @SerializedName("patient_visit_id")
    var patientVisitId: String? = null,
    @SerializedName("tenant_id")
    var tenantId: String? = null
)