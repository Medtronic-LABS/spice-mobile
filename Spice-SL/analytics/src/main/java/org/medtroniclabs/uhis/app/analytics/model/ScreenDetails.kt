package org.medtroniclabs.uhis.app.analytics.model

data class ScreenDetails(
    val userJourney: String,
    val startTime: String,
    val userID: String,
    val userRole: String? = null,
)
