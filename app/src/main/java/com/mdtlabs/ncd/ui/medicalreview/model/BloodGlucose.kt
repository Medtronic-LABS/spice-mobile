package com.mdtlabs.ncd.ui.medicalreview.model

data class BloodGlucose(
    val assessmentDate: String? = null,
    val last_meal_time: String? = null,
    val blood_glucose: String? = null,
    val glucose_value: String? = null,
    val glucose_type: String? = null,
    val hba1c: String? = null
)