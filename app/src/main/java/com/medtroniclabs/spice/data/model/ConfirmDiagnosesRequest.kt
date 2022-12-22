package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class ConfirmDiagnosesRequest(
    @SerializedName("confirm_diagnosis")
    var confirmDiagnosis: ArrayList<String>? = null,
    @SerializedName("diagnosis_comments")
    var diagnosisComments: String? = null,
    @SerializedName("tenant_id")
    var tenantId: Long? = null,
    @SerializedName("patient_track_id")
    var patientTrackId: Long? = null
)