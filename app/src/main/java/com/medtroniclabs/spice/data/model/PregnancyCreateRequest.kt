package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PregnancyCreateRequest(
    var _id: String?,
    @SerializedName("patient_pregnancy_id")
    var patientPregnancyId: String?,
    @SerializedName("patient_track_id")
    var patientTrackId: String?,
    @SerializedName("tenant_id")
    var tenantId: String?,
    var gravida: Int? = null,
    var parity: Int? = null,
    var temperature: Double? = null,
    @SerializedName("last_menstrual_period_date")
    var lastMenstrualPeriodDate: String? = null,
    @SerializedName("estimated_delivery_date")
    var estimatedDeliveryDate: String? = null,
    @SerializedName("pregnancy_fetuses_number")
    var pregnancyFetusesNumber: Int? = null,
    var diagnosis: ArrayList<String>? = null,
    @SerializedName("is_on_treatment")
    var isOnTreatment: Boolean? = null,
    @SerializedName("diagnosis_time")
    var diagnosisTime: String? = null,
    @SerializedName("gestational_age")
    var gestationalAge: Int? = null,
    @SerializedName("unit_measurement")
    var unitMeasurement: String? = null,
)
