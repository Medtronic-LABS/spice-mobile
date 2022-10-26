package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class LabTestListResponse(
    var patientLabTest: ArrayList<LabTestModel>? = null,
    @SerializedName("patient_labtest_dates")
    var patientLabtestDates: ArrayList<HashMap<String, Any>>? = null
)