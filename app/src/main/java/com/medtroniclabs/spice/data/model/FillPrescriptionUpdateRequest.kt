package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class FillPrescriptionUpdateRequest(
    @SerializedName("patient_track_id")
    val patientTrackId: String,
    @SerializedName("tenant_id")
    val tenantId: String,
    @SerializedName("patient_visit_id")
    val patientVisitId: String,
    val fillprescriptions: ArrayList<FillPrescription>
)

data class FillPrescription(
    val _id: String,
    val prescription: String,
    @SerializedName("prescription_filled_days")
    var prescriptionFilledDays: Int = 0,
    var reason: String? = null,
    @SerializedName("other_reason_detail")
    var otherReasonDetail: String? = null,
    @SerializedName("instruction_note")
    var instructionNote: String = "",
    @SerializedName("instruction_updated")
    var instructionUpdated: Boolean = false
)