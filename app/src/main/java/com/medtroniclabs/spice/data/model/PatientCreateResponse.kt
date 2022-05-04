package com.medtroniclabs.spice.data.model

data class PatientCreateResponse(
    var enrollment: EnrollmentResponse? = EnrollmentResponse(),
    var glucose_log: GlucoseLogResponse? = GlucoseLogResponse(),
    var bp_log: BPLogResponse? = BPLogResponse(),
    var phq4: PHQ4Response? = PHQ4Response(),
    val is_confirm_diagnosis: Boolean? = false,
    val confirm_diagnosis: ArrayList<String>? = null,
    val provisional_diagnosis: ArrayList<String>? = null,
    var treatment_plan: ArrayList<TreatmentPlanResponse>? = null
)