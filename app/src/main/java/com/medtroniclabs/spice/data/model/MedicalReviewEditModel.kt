package com.medtroniclabs.spice.data.model

data class MedicalReviewEditModel(
    var initialRequest: initialEncounterRequest? = null,
    var continuousMedicalRequest: CreateContinuousMedicalRequest? = null
)