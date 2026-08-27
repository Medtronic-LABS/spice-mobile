package org.medtroniclabs.uhis.di

import org.medtroniclabs.uhis.app.analytics.auth.AuthTokenProvider
import org.medtroniclabs.uhis.common.SecuredPreference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [AuthTokenProvider] backed by the app's encrypted [SecuredPreference] store.
 *
 * Bound to [AuthTokenProvider] via [org.medtroniclabs.uhis.di.AppModule.provideAuthTokenProvider]
 * so `UploadWorker` (in the `analytics` module, which has no dependency on `app`) can read the
 * current token at execution time without it ever being copied into WorkManager's `Data`.
 */
@Singleton
class SecuredPreferenceAuthTokenProvider @Inject constructor() : AuthTokenProvider {
    override fun getToken(): String = SecuredPreference.getString(SecuredPreference.EnvironmentKey.TOKEN.toString()).orEmpty()
}
