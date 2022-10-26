package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SummaryResponse(
    @SerializedName("patient_details")
    var patientDetails: Patient?,
    @SerializedName("reviewer_details")
    var reviewerDetails: ReviewerDetails?,
    @SerializedName("is_signed")
    var isSigned: Boolean = false,
    @SerializedName("medical_reviews")
    var medicalReviews: ArrayList<MedicalReview>,
    var prescriptions: ArrayList<SummaryPrescription>,
    var investigations: ArrayList<LabTestHistory>,
    @SerializedName("medical_review_dates")
    var medicalReviewDates: ArrayList<VisitDateModel>? = null,
    @SerializedName("reviewed_at")
    var reviewedAt: String?=null,
    @SerializedName("medical_review_frequency")
    var medicalReviewFrequency: String? = null,
    var refreshPatientDetails: Boolean = false
)

data class Patient(
    @SerializedName("is_confirm_diagnosis")
    var isConfirmDiagnosis: Boolean = false,
    @SerializedName("provisional_diagnosis")
    var provisionalDiagnosis: ArrayList<String>? = null,
    @SerializedName("confirm_diagnosis")
    var confirmDiagnosis: ArrayList<String>? = null
)

data class ReviewerDetails(
    @SerializedName("first_name")
    var firstName: String,
    @SerializedName("last_name")
    var lastName: String,
    var username: String? = null
)

data class MedicalReview(
    var _id: String,
    @SerializedName("patient_visit_id")
    var patientVisitId: String,
    var complaints: ArrayList<String>? = null,
    @SerializedName("physical_exams")
    var physicalExams: ArrayList<String>? = null,
    @SerializedName("clinical_note")
    var clinicalNote: String? = null,
    @SerializedName("reviewed_at")
    var reviewedAt: String? = null,
    @SerializedName("complaint_comments")
    var complaintComments: String? = null,
    @SerializedName("physical_exam_comments")
    var physicalExamComments: String? = null
)

data class SummaryPrescription(
    var _id: String,
    @SerializedName("medication_name")
    var medicationName: String,
    @SerializedName("dosage_unit_value")
    var dosageUnitValue: String,
    @SerializedName("dosage_unit_name")
    var dosageUnitName: String,
    @SerializedName("dosage_frequency_name")
    var dosageFrequencyName: String,
    @SerializedName("prescribed_days")
    var prescribedDays: Int,
    @SerializedName("instruction_note")
    var instructionNote: String,
    @SerializedName("dosage_form_name")
    var dosageFormName: String
)