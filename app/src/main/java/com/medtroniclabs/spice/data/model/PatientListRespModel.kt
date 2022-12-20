package com.medtroniclabs.spice.data.model

data class PatientListRespModel(
    val id: Int? = null,
    val nationalId: String? = null,
    val programId: Int? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val gender: String? = null,
    val age: Int? = null,
    val patientStatus: String? = null,
    val enrollmentAt: String? = null,
    val patientId: String? = null,
    val initialReview: Boolean? = null,
    val redRiskPatient: Boolean? = null
)