package com.medtroniclabs.spice.data.model

data class PregnancyCreateRequest(
    var _id: String?,
    var patient_pregnancy_id: String?,
    var patient_track_id: String?,
    var tenant_id: String?,
    var gravida: Int? = null,
    var parity: Int? = null,
    var temperature: Double? = null,
    var last_menstrual_period_date: String? = null,
    var estimated_delivery_date: String? = null,
    var pregnancy_fetuses_number: Int? = null,
    var diagnosis: ArrayList<String>? = null,
    var is_on_treatment: Boolean? = null,
    var diagnosis_time: String? = null,
    var gestational_age: Int? = null,
    var unit_measurement: String? = null,
)
