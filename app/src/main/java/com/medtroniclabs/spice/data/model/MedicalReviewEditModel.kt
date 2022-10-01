package com.medtroniclabs.spice.data.model

data class MedicalReviewEditModel(
    var initial_medical_review: initialEncounterRequest? = null,
    var continuous_medical_review: CreateContinuousMedicalRequest? = null,
    var patient_track_id: String? = null,
    var patient_visit_id: String? = null,
    var tenant_id: String? = null
)