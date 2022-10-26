package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientLabTestHistoryResponse(
    val total: Int,
    val patientLabTest: ArrayList<LabTestHistory>,
    @SerializedName("patient_labtest_dates")
    val patientLabtestDates: ArrayList<VisitDateModel>
)

data class LabTestHistory(
    @SerializedName("labtest_name")
    val labtestName: String,
    @SerializedName("referred_date")
    val referredDate: String,
    @SerializedName("patient_visit_id")
    val patientVisitId: String
)
