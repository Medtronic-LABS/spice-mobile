package com.medtroniclabs.spice.data.model

data class SortModel(
    var isRedRiskPatientAsc: Boolean? = null,
    var isLatestAssessment: Boolean? = null,
    var isMedicalReviewDueDate: Boolean? = null,
    var isHighLowBP: Boolean? = null,
    var isHighLowBG: Boolean? = null,
    var isAssessmentDueDate: Boolean? = null
)