package org.medtroniclabs.uhis.app.analytics.auth

/**
 * Supplies the current auth token to the analytics module at the point of use.
 *
 * `UploadWorker` calls [getToken] when it's about to make an upload request, instead of
 * receiving the token via WorkManager's `Data` - which WorkManager persists unencrypted in its
 * own database. The `analytics` module has no visibility into how/where the app stores the
 * token, so this interface is implemented downstream in the `app` module
 * (see `SecuredPreferenceAuthTokenProvider`) and injected via Hilt.
 */
interface AuthTokenProvider {
    /**
     * Returns the current auth token, or an empty string if the user isn't logged in / no
     * token is available.
     */
    fun getToken(): String
}
