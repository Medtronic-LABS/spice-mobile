package org.medtroniclabs.uhis.common

import androidx.work.Data
import org.medtroniclabs.uhis.BuildConfig
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.network.NetworkConstants

/**
 * Builds the [Data] passed to UploadWorker, shared by both the periodic schedule
 * (LandingActivity) and the background-flush trigger (SpiceBaseApplication) so the two call
 * sites can't drift out of sync.
 */
object AnalyticsInputDataFactory {
    fun build(): Data =
        Data
            .Builder()
            .apply {
                putString(
                    AnalyticsDefinedParams.BASE_URL,
                    NetworkConstants.BASE_URL,
                )
                putString(
                    AnalyticsDefinedParams.BUILD_TYPE,
                    BuildConfig.BUILD_TYPE,
                )
                putString(
                    AnalyticsDefinedParams.USER_ID,
                    SecuredPreference.getUserId().toString(),
                )
                putString(
                    AnalyticsDefinedParams.ROLE,
                    SecuredPreference.getRole(),
                )
            }.build()
}
