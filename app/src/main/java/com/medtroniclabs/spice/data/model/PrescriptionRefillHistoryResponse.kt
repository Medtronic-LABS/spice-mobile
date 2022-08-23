package com.medtroniclabs.spice.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class PrescriptionRefillHistoryResponse (
    val _id: String?,
    val medication_name: String?,
    val dosage_unit_name: String?,
    val dosage_unit_value: String?,
    val dosage_form_name: String?,
    val dosage_frequency_name: String?,
    val instruction_note: String?,
    val end_date: String?,
    val prescribed_days: Int?,
    val remaining_prescription_days: Int?,
    val prescription_filled_days: Int?,
    val tenant_id: String?,
    val prescription: String?,
    val created_at: String,
    val classification_name: String?,
    val brand_name: String?,
) : Parcelable