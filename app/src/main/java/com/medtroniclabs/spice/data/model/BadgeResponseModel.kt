package com.medtroniclabs.spice.data.model

data class BadgeResponseModel(
    var prescriptionDaysCompletedCount: Int?,
    var nonReviewedTestCount: Int?,
    var nutritionLifestyleReviewedCount: Int?
)