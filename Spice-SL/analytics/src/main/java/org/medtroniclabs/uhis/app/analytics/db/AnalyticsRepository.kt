package org.medtroniclabs.uhis.app.analytics.db

import android.content.Context
import org.medtroniclabs.uhis.app.analytics.model.Analytics
import org.medtroniclabs.uhis.app.analytics.model.AppAnalyticDetail
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsUtils
import timber.log.Timber

class AnalyticsRepository(private val ctx: Context) {
    private val dao: AnalyticsDao by lazy {
        AnalyticsDatabase.getInstance(ctx).analyticsDao()
    }

    // Analytics logging is best-effort and must never crash the caller (setAnalyticsData() is
    // invoked from routine UI actions all over the app) - swallow DB failures here instead.
    private suspend fun insertAnalyticsSafely(analytics: Analytics): Long =
        try {
            dao.insertAnalytics(analytics)
        } catch (e: Exception) {
            Timber.tag("Analytics").e(e, "Failed to insert analytics event: %s", analytics.eventType)
            -1L
        }

    suspend fun logEvent(
        eventName: String,
        parameter: Map<String, Any?>,
        lastSyncDate: String?,
    ): Long =
        insertAnalyticsSafely(
            Analytics(
                eventType = eventName,
                parameter = AnalyticsUtils.mapToString(parameter),
                lastSyncDate = lastSyncDate,
                sessionId = AppAnalyticDetail.sessionId,
            ),
        )

    // Convenience overload for callers with no BaseViewModel (Workers, plain Repositories) -
    // builds the parameter map the same way BaseViewModel.setAnalyticsData() does, so those
    // call sites don't have to duplicate that logic themselves.
    suspend fun logEvent(
        eventName: String,
        isCompleted: Boolean = true,
        additionalParams: Map<String, Any?> = emptyMap(),
        lastSyncDate: String? = null,
    ): Long {
        val startTime = AppAnalyticDetail.startDateTime.ifEmpty { AnalyticsUtils.getCurrentDateTimeInLocalTime() }
        val parameter = AnalyticsUtils.createEventParameter(
            startTime = startTime,
            sessionId = AppAnalyticDetail.sessionId,
            isCompleted = isCompleted.toString(),
        ) + additionalParams
        return logEvent(eventName, parameter, lastSyncDate)
    }

    suspend fun getAllAnalytics(): List<Analytics> = dao.getAllAnalytics()

    suspend fun insertUserJourney(userJourney: String): Long =
        insertAnalyticsSafely(
            Analytics(
                eventType = AnalyticsDefinedParams.SESSION_TRACKING,
                parameter = AnalyticsUtils.mapToString(
                    AnalyticsUtils.createEventParameter(
                        startTime = AppAnalyticDetail.startDateTime,
                        sessionId = AppAnalyticDetail.sessionId,
                        endTime = null,
                        userJourney = userJourney,
                    ),
                ),
                sessionId = AppAnalyticDetail.sessionId,
            ),
        )

    suspend fun deleteAnalyticsByIds(ids: List<Long>) = dao.deleteAnalyticsByIds(ids)
}
