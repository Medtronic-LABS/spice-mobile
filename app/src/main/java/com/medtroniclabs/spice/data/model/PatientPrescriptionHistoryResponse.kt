package com.medtroniclabs.spice.data.model

import android.os.Parcelable
import kotlinx.android.parcel.Parcelize

data class PatientPrescriptionHistoryResponse(
    val patient_prescription: ArrayList<PatientPrescription>,
    val prescription_history_dates: ArrayList<VisitDateModel>
)
@Parcelize
data class PatientPrescription(
    val medication_name: String?,
    val dosage: String?,
    val unit: String?,
    val frequency: String?,
    val patient_visit_id: String?,
    val prescribed_at: String,
    val prescribed_since: String?,
    val form: String?,
    val days_prescribed: Int?,
    val instruction: String?,
) : Parcelable