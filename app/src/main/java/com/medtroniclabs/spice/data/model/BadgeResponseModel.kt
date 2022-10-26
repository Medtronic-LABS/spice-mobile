package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class BadgeResponseModel(
    @SerializedName("prescription_daysCompletedCount")
    var prescriptionDayscompletedcount: Int?,
    @SerializedName("nonReviewed_TestCount")
    var nonreviewedTestcount: Int?,
    @SerializedName("nutrition_lifestyle_reviewed_count")
    var nutritionLifestyleReviewedCount: Int?
)