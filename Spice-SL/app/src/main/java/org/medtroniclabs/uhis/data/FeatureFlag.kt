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
}
