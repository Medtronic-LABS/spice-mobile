package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientPrescriptionModel(
    var _id: String? = null,
    @SerializedName("tenant_id")
    var tenantId: String? = null,
    @SerializedName("patient_visit_id")
    var patientVisitId: String? = null,
    @SerializedName("patient_track_id")
    var patientTrackId: String? = null,
    @SerializedName("is_deleted")
    var isDeleted: Boolean? = null,
    var prescription: ArrayList<PrescriptionModel>? = null,
    var items: ArrayList<PrescriptionModel>? = null,
    @SerializedName("discontinued_reason")
    var discontinuedReason: String? = null,
    @SerializedName("last_refill_visit_id")
    var lastRefillVisitId: String? = null
)