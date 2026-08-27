package org.medtroniclabs.uhis.di

import org.medtroniclabs.uhis.app.analytics.auth.LastSyncDateProvider
import org.medtroniclabs.uhis.common.SecuredPreference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [LastSyncDateProvider] backed by the app's encrypted [SecuredPreference] store.
 *
 * Bound to [LastSyncDateProvider] via [org.medtroniclabs.uhis.di.AppModule.provideLastSyncDateProvider]
 * so `UploadWorker` (in the `analytics` module, which has no dependency on `app`) can read the
 * last successful sync timestamp at execution time without storing it on every analytics row.
 */
@Singleton
class SecuredPreferenceLastSyncDateProvider @Inject constructor() : LastSyncDateProvider {
    override fun getLastSyncDate(): String = SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name) ?: ""
}
