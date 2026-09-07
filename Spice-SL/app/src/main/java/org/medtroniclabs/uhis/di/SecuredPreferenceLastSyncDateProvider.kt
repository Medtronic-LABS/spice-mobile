package org.medtroniclabs.uhis.di

import org.medtroniclabs.uhis.app.analytics.auth.LastSyncDateProvider
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.common.SecuredPreference.EnvironmentKey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [LastSyncDateProvider] backed by the app's encrypted [SecuredPreference] store.
 *
 * Bound to [LastSyncDateProvider] via [org.medtroniclabs.uhis.di.AppModule.provideLastSyncDateProvider]
 * so `UploadWorker` (in the `analytics` module, which has no dependency on `app`) can read the
 * last successful sync timestamps at execution time without storing them on every analytics row.
 */
@Singleton
class SecuredPreferenceLastSyncDateProvider @Inject constructor() : LastSyncDateProvider {
    override fun getLastSyncDate(): String = preference(EnvironmentKey.SERVER_LAST_SYNCED)

    override fun getHouseholdsLastSyncDate(): String = preference(EnvironmentKey.HOUSEHOLDS_LAST_SYNCED)

    override fun getMembersLastSyncDate(): String = preference(EnvironmentKey.MEMBERS_LAST_SYNCED)

    override fun getPregnancyInfoLastSyncDate(): String = preference(EnvironmentKey.PREGNANCY_INFO_LAST_SYNCED)

    override fun getFollowUpsLastSyncDate(): String = preference(EnvironmentKey.FOLLOW_UPS_LAST_SYNCED)

    private fun preference(key: EnvironmentKey): String = SecuredPreference.getString(key.name) ?: ""
}
