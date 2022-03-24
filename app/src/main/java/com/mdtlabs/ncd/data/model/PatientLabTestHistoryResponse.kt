package com.mdtlabs.ncd.data.model

data class PatientLabTestHistoryResponse(
    val total: Int,
    val patientLabTest: ArrayList<LabTestHistory>,
    val patient_labtest_dates: ArrayList<VisitDateModel>
)

data class LabTestHistory(
    val labtest_name: String,
    val referred_date: String,
    val patient_visit_id: PatientVisit
)
