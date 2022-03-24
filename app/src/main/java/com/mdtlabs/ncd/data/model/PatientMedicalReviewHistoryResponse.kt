package com.mdtlabs.ncd.data.model

data class PatientMedicalReviewHistoryResponse(
    val patientMedicalReview: ArrayList<PatientMedicalReviewModel>,
    val patient_review_dates: ArrayList<VisitDateModel>
)


data class PatientMedicalReviewModel(
    val complaints: ArrayList<GeneralModel>,
    val physical_exams: ArrayList<GeneralModel>,
    val clinical_note: String,
    val patient_visit_id: PatientVisit,
    val reviewed_at: String
)

data class GeneralModel(val name: String, val _id: String)