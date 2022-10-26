package com.medtroniclabs.spice.data.model

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.android.parcel.Parcelize

data class PatientPrescriptionHistoryResponse(
    @SerializedName("patient_prescription")
    val patientPrescription: ArrayList<PatientPrescription>,
    @SerializedName("prescription_history_dates")
    val prescriptionHistoryDates: ArrayList<VisitDateModel>
)
@Parcelize
data class PatientPrescription(
    @SerializedName("medication_name")
    val medicationName: String?,
    val dosage: String?,
    val unit: String?,
    val frequency: String?,
    @SerializedName("patient_visit_id")
    val patientVisitId: String?,
    @SerializedName("prescribed_at")
    val prescribedAt: String,
    @SerializedName("prescribed_since")
    val prescribedSince: String?,
    val form: String?,
    @SerializedName("days_prescribed")
    val daysPrescribed: Int?,
    val instruction: String?,
) : Parcelable