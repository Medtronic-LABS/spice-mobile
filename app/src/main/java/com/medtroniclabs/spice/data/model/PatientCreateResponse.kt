package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class PatientCreateResponse(
    var enrollment: EnrollmentResponse? = EnrollmentResponse(),
    @SerializedName("glucose_log")
    var glucoseLog: GlucoseLogResponse? = GlucoseLogResponse(),
    @SerializedName("bp_log")
    var bpLog: BPLogResponse? = BPLogResponse(),
    var phq4: PHQ4Response? = PHQ4Response(),
    @SerializedName("is_confirm_diagnosis")
    val isConfirmDiagnosis: Boolean? = false,
    @SerializedName("confirm_diagnosis")
    val confirmDiagnosis: ArrayList<String>? = null,
    @SerializedName("provisional_diagnosis")
    val provisionalDiagnosis: ArrayList<String>? = null,
    @SerializedName("treatment_plan")
    var treatmentPlan: ArrayList<TreatmentPlanResponse>? = null
)