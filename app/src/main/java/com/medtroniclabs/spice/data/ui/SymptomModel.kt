package com.medtroniclabs.spice.data.ui

class SymptomModel(
    val _id: String,
    val symptom: String,
    var isSelected: Boolean = false,
    val type: String? = null,
    val viewType: Int = 0,
    var otherSymptom: String? = null
)
