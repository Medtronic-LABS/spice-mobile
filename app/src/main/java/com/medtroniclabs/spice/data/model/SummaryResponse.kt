package com.medtroniclabs.spice.data.model

data class SummaryResponse(
    var patient_details: Patient?,
    var reviewer_details: ReviewerDetails?,
    var is_signed: Boolean = false,
    var medical_reviews: ArrayList<MedicalReview>,
    var prescriptions: ArrayList<SummaryPrescription>,
    var investigations: ArrayList<LabTestHistory>,
    var medical_review_dates: ArrayList<VisitDateModel>? = null,
    var reviewed_at: String?=null,
    var medical_review_frequency: String? = null,
    var refreshPatientDetails: Boolean = false
)

data class Patient(
    var is_confirm_diagnosis: Boolean = false,
    var provisional_diagnosis: ArrayList<String>? = null,
    var confirm_diagnosis: ArrayList<String>? = null
)

data class ReviewerDetails(
    var first_name: String,
    var last_name: String,
    var username: String? = null
)

data class MedicalReview(
    var _id: String,
    var patient_visit_id: String,
    var complaints: ArrayList<String>? = null,
    var physical_exams: ArrayList<String>? = null,
    var clinical_note: String? = null,
    var reviewed_at: String? = null,
    var complaint_comments: String? = null,
    var physical_exam_comments: String? = null
)

data class SummaryPrescription(
    var _id: String,
    var medication_name: String,
    var dosage_unit_value: String,
    var dosage_unit_name: String,
    var dosage_frequency_name: String,
    var prescribed_days: Int,
    var instruction_note: String,
    var dosage_form_name: String
)