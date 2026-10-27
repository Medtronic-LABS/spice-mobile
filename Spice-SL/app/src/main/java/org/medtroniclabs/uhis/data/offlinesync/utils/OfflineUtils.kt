package org.medtroniclabs.uhis.data.offlinesync.utils

import org.medtroniclabs.uhis.BuildConfig
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference
import timber.log.Timber
import java.util.UUID

object OfflineUtils {
    fun getRequestObject(): MutableMap<String, Any> {
        val map = mutableMapOf<String, Any>()
        map[OfflineConstant.REQUEST_ID] = UUID.randomUUID().toString()
        map[OfflineConstant.APP_VERSION_NAME] = BuildConfig.VERSION_NAME
        map[OfflineConstant.APP_VERSION_CODE] = BuildConfig.VERSION_CODE
        SecuredPreference.getDeviceId()?.let {
            map[OfflineConstant.DEVICE_ID] = it
        }
        map[DefinedParams.APP_TYPE] = DefinedParams.COMMUNITY
        return map
    }

    /**
     * Clears [SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID], but only when it still
     * holds [polledRequestId] - the batch the caller actually polled.
     *
     * Two pollers run concurrently: `ScheduledSyncWork` reads the id from preferences, while
     * `GetSyncStatusWorker` holds one captured in its `inputData` when it was enqueued and never
     * re-reads it. Clearing unconditionally therefore lets a poller finishing with a superseded
     * id delete the tracking for a batch posted after it started.
     *
     * Observed on 11-Oct-2026: batch `2b0d6711` was created at 19:02:25.781 and polled once at
     * 19:02:36.207, which came back inconclusive. At 19:02:43.416 a worker still holding the
     * previous batch's id finished and cleared the preference - which by then held `2b0d6711` -
     * so no retry could ever target that batch again and the backend's confirmed results were
     * never collected. A caller holding no id of its own has nothing to clear and must leave the
     * preference alone.
     *
     * @return true when the preference was cleared.
     */
    fun clearSyncRequestIdIfOwned(polledRequestId: String?): Boolean {
        if (polledRequestId.isNullOrBlank()) {
            Timber.tag(OfflineConstant.OFFLINE_SYNC_TAG).d("No request id polled - leaving OFFLINE_SYNC_REQUEST_ID untouched")
            return false
        }

        val storedRequestId =
            SecuredPreference
                .getStringArray(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name)
                ?.firstOrNull()

        if (storedRequestId != polledRequestId) {
            Timber.tag(OfflineConstant.OFFLINE_SYNC_TAG).w(
                "Not clearing request id: polled=%s but stored=%s (a newer batch owns it)",
                polledRequestId,
                storedRequestId,
            )
            return false
        }

        SecuredPreference.remove(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name, commit = true)
        return true
    }
}
