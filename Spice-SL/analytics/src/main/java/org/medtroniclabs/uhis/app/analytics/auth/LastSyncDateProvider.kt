package org.medtroniclabs.uhis.app.analytics.auth

/**
 * Supplies the app's last successful backend sync timestamps to the analytics module at the
 * point of use.
 *
 * `UploadWorker` calls these when building the upload payload, instead of persisting the
 * values on every analytics row. The `analytics` module has no visibility into how/where
 * the app stores those timestamps, so this interface is implemented downstream in the
 * `app` module (see `SecuredPreferenceLastSyncDateProvider`) and injected via Hilt.
 */
interface LastSyncDateProvider {
    /**
     * Combined last-sync watermark (min of the four entity APIs), or empty if none has been recorded.
     */
    fun getLastSyncDate(): String

    /** Last successful households download, or empty if none has been recorded. */
    fun getHouseholdsLastSyncDate(): String

    /** Last successful members download, or empty if none has been recorded. */
    fun getMembersLastSyncDate(): String

    /** Last successful pregnancy-info download, or empty if none has been recorded. */
    fun getPregnancyInfoLastSyncDate(): String

    /** Last successful follow-ups download, or empty if none has been recorded. */
    fun getFollowUpsLastSyncDate(): String
}
