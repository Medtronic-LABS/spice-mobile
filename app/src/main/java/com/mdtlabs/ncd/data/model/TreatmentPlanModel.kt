package com.mdtlabs.ncd.data.model

data class TreatmentPlanModel(
    val id: String? = null,
    val label_name: String? = null,
    val frequency_key: String? = null,
    val options: ArrayList<String>? = null,
)
