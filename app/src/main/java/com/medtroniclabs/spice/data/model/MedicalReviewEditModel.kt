package com.medtroniclabs.spice.data.model

import android.os.Bundle

data class MedicalReviewEditModel(
    var initialRequest: initialEncounterRequest? = null,
    var continuousMedicalRequest: CreateContinuousMedicalRequest? = null
)