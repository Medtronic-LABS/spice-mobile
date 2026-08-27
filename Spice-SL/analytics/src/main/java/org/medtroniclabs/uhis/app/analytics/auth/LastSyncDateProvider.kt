package org.medtroniclabs.uhis.app.analytics.auth

/**
 * Supplies the app's last successful backend sync timestamp to the analytics module at the
 * point of use.
 *
 * `UploadWorker` calls [getLastSyncDate] when building the upload payload, instead of
 * persisting the value on every analytics row. The `analytics` module has no visibility
 * into how/where the app stores that timestamp, so this interface is implemented
 * downstream in the `app` module (see `SecuredPreferenceLastSyncDateProvider`) and
 * injected via Hilt.
 */
interface LastSyncDateProvider {
    /**
     * Returns the last synced-at timestamp, or empty if none has been recorded.
     */
    fun getLastSyncDate(): String
}
