package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class FillPrescriptionListResponse(
    val _id: String,
    @SerializedName("medication_name")
    val medicationName: String,
    @SerializedName("dosage_unit_name")
    val dosageUnitName: String?,
    @SerializedName("dosage_unit_value")
    val dosageUnitValue: String,
    @SerializedName("dosage_form_name")
    val dosageFormName: String,
    @SerializedName("dosage_frequency_name")
    val dosageFrequencyName: String,
    @SerializedName("prescribed_days")
    val prescribedDays: Int,
    @SerializedName("instruction_note")
    var instructionNote: String = "",
    @SerializedName("end_date")
    val endDate: String,
    @SerializedName("remaining_prescription_days")
    val remainingPrescriptionDays: Int,
    @SerializedName("prescription_filled_days")
    var prescriptionFilledDays: Int? = null,
    val tenant_id: String,
    var reason: String? = null,
    var other_reason_detail: String? = null,
    var instruction_updated: Boolean = false,
    var prescription: String,
    var created_at: String,
    var classification_name: String,
    var brand_name: String,
    var instruction_modified: String?,
) {
    var isSelected: Boolean = false
}