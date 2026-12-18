package org.medtroniclabs.uhis.data

/**
 * Feature flags the backend can enable, received as the `features` list on
 * `/spice-service/static-data/user-data`. A flag is on only while the latest user-data
 * response lists it. Gson reads a value this enum doesn't know as null, so the response
 * field is typed `List<FeatureFlag?>`.
 */
enum class FeatureFlag {
    /**
     * Tele Support follow-up tabs load from the `cfr-service` follow-up list, with calls made
     * today applied from the device.
     */
    FOLLOW_UP_LIST_V2,

    /**
     * The Support dialog sends a multipart `/user-service/user/support` request, with a copy of
     * the device's app data unless the health worker unchecks it. Off, it posts the existing JSON support request.
     */
    SEND_APP_DATA_TO_SUPPORT,
}
