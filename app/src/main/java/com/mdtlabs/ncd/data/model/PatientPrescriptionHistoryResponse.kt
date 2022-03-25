package com.mdtlabs.ncd.data.model

data class PatientPrescriptionHistoryResponse(
    val patient_prescription: ArrayList<PatientPrescription>,
    val prescription_history_dates: ArrayList<VisitDateModel>
)

data class PatientPrescription(
    val medication_name: String,
    val dosage: String,
    val unit: String,
    val frequency: String,
    val patient_visit_id: PatientVisit,
    val prescribed_at: String
)