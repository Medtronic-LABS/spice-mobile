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
    @SerializedName("tenant_id")
    val tenantId: String,
    var reason: String? = null,
    @SerializedName("other_reason_detail")
    var otherReasonDetail: String? = null,
    @SerializedName("instruction_updated")
    var instructionUpdated: Boolean = false,
    var prescription: String,
    @SerializedName("created_at")
    var createdAt: String,
    @SerializedName("classification_name")
    var classificationName: String,
    @SerializedName("brand_name")
    var brandName: String,
    @SerializedName("instruction_modified")
    var instructionModified: String?,
) {
    var isSelected: Boolean = false
}