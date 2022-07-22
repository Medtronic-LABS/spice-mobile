package com.medtroniclabs.spice.data.model

data class BadgeResponseModel(
    var prescription_daysCompletedCount: Int?,
    var nonReviewed_TestCount: Int?,
    var nutrition_lifestyle_reviewed_count: Int?
)