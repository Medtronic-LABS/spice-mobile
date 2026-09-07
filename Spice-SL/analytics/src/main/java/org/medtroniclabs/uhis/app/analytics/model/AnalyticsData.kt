package org.medtroniclabs.uhis.app.analytics.model

import com.google.gson.JsonElement

data class AnalyticsData(
    val deviceDetails: DeviceDetail = DeviceDetail(),
    val userAnalytics: AnalyticsDetail,
)

data class AnalyticsDetail(
    val userId: String,
    val lastSyncDate: String,
    val householdsLastSyncDate: String,
    val membersLastSyncDate: String,
    val pregnancyInfoLastSyncDate: String,
    val followUpsLastSyncDate: String,
    val role: String,
    val analytics: List<AnalyticsEvent>,
)

data class AnalyticsEvent(
    val eventId: String,
    val eventType: String,
    val parameter: JsonElement,
    val createdAt: String,
    val sessionId: String? = null,
)

data class DeviceDetail(
    val appVersion: String = AppAnalyticDetail.appVersion,
    val deviceName: String = android.os.Build.MODEL,
    val apiVersion: Int = android.os.Build.VERSION.SDK_INT,
)
