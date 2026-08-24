package org.medtroniclabs.uhis.app.analytics.db

import android.content.Context
import org.medtroniclabs.uhis.app.analytics.model.Analytics
import org.medtroniclabs.uhis.app.analytics.model.ScreenDetails
import org.medtroniclabs.uhis.app.analytics.model.UserDetail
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
                userId = UserDetail.userId,
                role = UserDetail.role,
                eventType = eventName,
                parameter = AnalyticsUtils.mapToString(parameter),
                lastSyncDate = lastSyncDate,
                sessionId = UserDetail.sessionId,
            ),
        )

    suspend fun getAllAnalytics(): List<Analytics> = dao.getAllAnalytics()

    suspend fun insertUserJourney(userJourney: String): Long =
        insertAnalyticsSafely(
            Analytics(
                userId = UserDetail.userId,
                role = UserDetail.role,
                eventType = AnalyticsDefinedParams.SESSION_TRACKING,
                parameter = AnalyticsUtils.mapToString(
                    AnalyticsUtils.createEventParameter(
                        startTime = UserDetail.startDateTime,
                        sessionId = UserDetail.sessionId,
                        endTime = null,
                        userJourney = ScreenDetails(
                            userJourney = userJourney,
                            startTime = UserDetail.startDateTime,
                            userID = UserDetail.userId,
                            userRole = UserDetail.role,
                        ),
                    ),
                ),
                sessionId = UserDetail.sessionId,
            ),
        )

    suspend fun deleteAnalyticsByIds(ids: List<Long>) = dao.deleteAnalyticsByIds(ids)
}
