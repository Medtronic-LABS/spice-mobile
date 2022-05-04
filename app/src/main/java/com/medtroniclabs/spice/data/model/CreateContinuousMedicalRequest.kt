package com.medtroniclabs.spice.data.model

data class CreateContinuousMedicalRequest(
    var patient_track_id: String? = null,
    var complaints: ArrayList<String>? = null,
    var physical_exams: ArrayList<String>? = null,
    var physical_exam_comments: String? = null,
    var clinical_note: String? = null,
    var tenant_id: String? = null,
    var complaint_comments: String? = null,
    var patient_visit_id: String? = null
)