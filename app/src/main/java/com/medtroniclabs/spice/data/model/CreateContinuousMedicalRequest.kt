package com.medtroniclabs.spice.data.model

data class CreateContinuousMedicalRequest(
    var complaints: ArrayList<String>? = null,
    var physical_exams: ArrayList<String>? = null,
    var physical_exam_comments: String? = null,
    var clinical_note: String? = null,
    var complaint_comments: String? = null,
)