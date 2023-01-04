package com.medtroniclabs.spice.data.model


data class ConfirmDiagnosesRequest(
    var confirmDiagnosis: ArrayList<String>? = null,
    var diagnosisComments: String? = null,
    var patientTrackId: Long? = null
)