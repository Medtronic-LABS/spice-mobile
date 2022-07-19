package com.medtroniclabs.spice.data.model

data class PatientPrescriptionModel(
    var _id: String? = null,
    var tenant_id: String? = null,
    var patient_visit_id: String? = null,
    var patient_track_id: String? = null,
    var is_deleted: Boolean? = null,
    var prescription: ArrayList<PrescriptionModel>? = null,
    var items: ArrayList<PrescriptionModel>? = null,
    var discontinued_reason: String? = null,
    var last_refill_visit_id: String? = null
)