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
    ): Long =
        insertAnalyticsSafely(
            Analytics(
                eventType = eventName,
                parameter = AnalyticsUtils.mapToString(parameter),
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
    ): Long {
        val startTime = AppAnalyticDetail.startDateTime.ifEmpty { AnalyticsUtils.getCurrentDateTimeInLocalTime() }
        val parameter = AnalyticsUtils.createEventParameter(
            startTime = startTime,
            isCompleted = isCompleted.toString(),
        ) + additionalParams
        return logEvent(eventName, parameter)
    }

    suspend fun getAllAnalytics(limit: Int = AnalyticsDefinedParams.MAX_EVENTS_PER_UPLOAD): List<Analytics> = dao.getAllAnalytics(limit)

    suspend fun insertUserJourney(userJourney: String): Long =
        insertAnalyticsSafely(
            Analytics(
                eventType = AnalyticsDefinedParams.SESSION_TRACKING,
                parameter = AnalyticsUtils.mapToString(
                    AnalyticsUtils.createEventParameter(
                        startTime = AppAnalyticDetail.startDateTime,
                        endTime = null,
                        userJourney = userJourney,
                    ),
                ),
                sessionId = AppAnalyticDetail.sessionId,
            ),
        )

    // No try/catch here, unlike the insert path: a failed drain means the next run re-uploads
    // everything it just sent, so the caller has to see the failure and retry the run.
    suspend fun deleteAnalyticsByIds(ids: List<Long>) = dao.deleteAnalyticsByIdsInBatches(ids)
}
