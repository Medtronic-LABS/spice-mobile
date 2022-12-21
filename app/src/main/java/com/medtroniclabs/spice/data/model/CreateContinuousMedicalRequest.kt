package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class CreateContinuousMedicalRequest(
    var complaints: ArrayList<Long>? = null,
    var physicalExams: ArrayList<Long>? = null,
    var physicalExamComments: String? = null,
    @SerializedName("clinical_note")
    var clinicalNote: String? = null,
    var complaintComments: String? = null,
)