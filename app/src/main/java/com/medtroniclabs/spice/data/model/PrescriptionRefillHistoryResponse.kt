package com.medtroniclabs.spice.data.model

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class PrescriptionRefillHistoryResponse (
    val _id: String?,
    @SerializedName("medication_name")
    val medicationName: String?,
    @SerializedName("dosage_unit_name")
    val dosageUnitName: String?,
    @SerializedName("dosage_unit_value")
    val dosageUnitValue: String?,
    @SerializedName("dosage_form_name")
    val dosageFormName: String?,
    @SerializedName("dosage_frequency_name")
    val dosageFrequencyName: String?,
    @SerializedName("instruction_note")
    val instructionNote: String?,
    @SerializedName("end_date")
    val endDate: String?,
    @SerializedName("prescribed_days")
    val prescribedDays: Int?,
    @SerializedName("remaining_prescription_days")
    val remainingPrescriptionDays: Int?,
    @SerializedName("prescription_filled_days")
    val prescriptionFilledDays: Int?,
    @SerializedName("tenant_id")
    val tenantId: String?,
    val prescription: String?,
    @SerializedName("created_at")
    val createdAt: String,
    @SerializedName("classification_name")
    val classificationName: String?,
    @SerializedName("brand_name")
    val brandName: String?,
) : Parcelable