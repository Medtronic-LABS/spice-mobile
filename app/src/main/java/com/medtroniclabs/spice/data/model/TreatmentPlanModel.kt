package com.medtroniclabs.spice.data.model

data class TreatmentPlanModel(
    val forms: ArrayList<FormsData>? = null,
    var label_name: String? = null,
    var frequency_key: String? = null,
    val options: ArrayList<String>? = null,
)

data class FormsData(
    val label_name: String? = null,
    val frequency_key: String? = null
)
