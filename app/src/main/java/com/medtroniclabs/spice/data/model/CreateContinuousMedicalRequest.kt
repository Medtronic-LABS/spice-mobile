package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class CreateContinuousMedicalRequest(
    var complaints: ArrayList<String>? = null,
    @SerializedName("physical_exams")
    var physicalExams: ArrayList<String>? = null,
    @SerializedName("physical_exam_comments")
    var physicalExamComments: String? = null,
    @SerializedName("clinical_note")
    var clinicalNote: String? = null,
    @SerializedName("complaint_comments")
    var complaintComments: String? = null,
)