package com.mdtlabs.ncd.data.model

data class FillPrescriptionListResponse(
    val _id: String,
    val medication_name: String,
    val dosage_unit_name: String?,
    val dosage_unit_value: String,
    val dosage_form_name: String,
    val dosage_frequency_name: String,
    val prescribed_days: Int,
    var instruction_note: String? = null,
    val end_date: String,
    val remaining_prescription_days: Int,
    var prescription_filled_days: Int? = null,
    val tenant_id: String
) {
    var isSelected: Boolean = false
}