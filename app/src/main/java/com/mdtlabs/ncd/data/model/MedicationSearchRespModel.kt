package com.mdtlabs.ncd.data.model

data class MedicationSearchRespModel(
    val items: ArrayList<MedicationData>?
) {
    data class MedicationData(
        val _id: String?,
        val country: String?,
        val classification: String?,
        val medication_name: String?,
        val classification_name: String?,
        val brand: String?,
        val brand_name: String?,
        val dosage_form: String?,
        val dosage_name: String?,
        val dosage_unit: String?,
        val dosage_unit_value: String?,
    )
}