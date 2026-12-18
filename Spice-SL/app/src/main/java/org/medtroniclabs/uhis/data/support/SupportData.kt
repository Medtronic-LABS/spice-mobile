package org.medtroniclabs.uhis.data.support

import java.io.File

/**
 * The `request` part of the multipart `/user-service/user/support` upload. [requestId] is
 * created once per send and reused on every retry, so the backend keeps one ticket.
 */
data class SupportDataRequest(
    val healthFacilityId: Long,
    val summary: String,
    val requestId: String,
)

/**
 * Body entity of a successful support request.
 */
data class SupportDataResponse(
    val ticketRef: String? = null,
)

/**
 * A support request waiting to be sent, kept as is for retries. [file] is the app data zip, or
 * null when the health worker chose not to include app data.
 */
data class SupportDataBundle(
    val requestId: String,
    val file: File?,
) {
    val sizeBytes: Long?
        get() = file?.length()
}

/**
 * `manifest.json` inside the bundle: the sync state the app keeps outside the database. User,
 * device and app details are recorded by the backend with the upload.
 */
data class SupportDataManifest(
    val lastSync: Map<String, String?>,
    val pendingSyncRequestIds: List<String>,
)
