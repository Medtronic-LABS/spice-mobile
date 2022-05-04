package com.medtroniclabs.spice.data.model

data class ConfirmDiagnosesRequest(
    var confirm_diagnosis: ArrayList<String>? = null,
    var diagnosis_comments: String? = null,
    var tenant_id: String? = null,
    var patient_track_id: String? = null
)