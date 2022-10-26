package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class ScreeningDetail(
    @SerializedName("patient_track_id")
    val patientTrackId: String,
    @SerializedName("screening_id")
    val screeningId: String,
    @SerializedName("is_assessment_data_required")
    val isAssessmentDataRequired: Boolean
)


