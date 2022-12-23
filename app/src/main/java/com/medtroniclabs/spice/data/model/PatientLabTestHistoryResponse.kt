package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientLabTestHistoryResponse(
    val total: Int,
    val patientLabTest: ArrayList<LabTestHistory>,
    @SerializedName("patient_labtest_dates")
    val patientLabtestDates: ArrayList<VisitDateModel>
)

data class LabTestHistory(
    @SerializedName("labTestName")
    val labtestName: String,
    @SerializedName("createdAt")
    val referredDate: String,
    val patientVisitId: Long
)
