package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class ScreeningDetail(
    @SerializedName("patient_track_id")
    val patientTrackId: Long,
    @SerializedName("screening_id")
    val screeningId: Long,
    @SerializedName("is_assessment_data_required")
    val isAssessmentDataRequired: Boolean
)


