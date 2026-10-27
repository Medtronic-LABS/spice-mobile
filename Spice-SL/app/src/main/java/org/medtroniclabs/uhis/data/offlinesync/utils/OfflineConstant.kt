package org.medtroniclabs.uhis.data.offlinesync.utils

object OfflineConstant {
    /**
     * Shared Timber tag for the upload/status/download pipeline, so one `adb logcat -s` filter
     * covers a whole sync cycle across the repository, both workers and the Room helper.
     */
    const val OFFLINE_SYNC_TAG = "OfflineSync"

    const val KEY_REQUESTS_ID = "key_requests_id"

    /**
     * Output key GetSyncStatusWorker reports a failure's cause under, so OfflineSyncActivity can
     * tell the causes apart instead of inferring "no network" from the key merely being present.
     */
    const val KEY_FAILURE_REASON = "failureReason"
    const val FAILURE_REASON_NO_NETWORK = "Network Not available"
    const val FAILURE_REASON_SYNC_IN_PROGRESS = "Background sync in progress"

    const val REQUEST_ID = "requestId"
    const val HOUSE_HOLDS = "households"
    const val HOUSE_HOLD_MEMBERS = "householdMembers"
    const val ASSESSMENTS = "assessments"
    const val FOLLOWUPS = "followUps"
    const val APP_VERSION_NAME = "appVersionName"
    const val APP_VERSION_CODE = "appVersionCode"
    const val DEVICE_ID = "deviceId"
    const val SYNC_MODE = "syncMode"

    const val SYNC_MODE_INITIAL = "InitialSync"
    const val SYNC_MODE_MANUAL = "ManualSync"
    const val SYNC_MODE_AUTOMATIC = "AutomaticSync"

    const val CONTACT_TRACING_YET_TO_TAKE = 0
}
