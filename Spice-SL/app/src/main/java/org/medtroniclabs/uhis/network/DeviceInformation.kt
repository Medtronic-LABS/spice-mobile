package org.medtroniclabs.uhis.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import org.medtroniclabs.uhis.common.AppConstants.ANDROID
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.ncd.DeviceDetails
import java.util.UUID

object DeviceInformation {
    /**
     * Builds the [DeviceDetails] for this device: its id, manufacturer, model, platform type, OS
     * release name (e.g. "14") and API level (e.g. 34, sent as `versionCode`).
     *
     * The id is the stored DEVICE_ID preference, so it matches the id other requests send. It
     * falls back to [resolveDeviceId] only if nothing has been stored yet.
     */
    fun getDeviceDetails(context: Context): DeviceDetails =
        DeviceDetails(
            deviceId = SecuredPreference.getDeviceId() ?: resolveDeviceId(context),
            name = Build.MANUFACTURER,
            model = Build.MODEL,
            type = ANDROID,
            version = Build.VERSION.RELEASE,
            versionCode = Build.VERSION.SDK_INT,
        )

    /**
     * Returns the device's ANDROID_ID, falling back to the previously stored device id and then to
     * a new random UUID when ANDROID_ID is unavailable, so the result is never null or blank.
     *
     * ANDROID_ID is used deliberately despite the HardwareIds lint: the backend needs an id that
     * survives reinstall and clear-data, which an app-generated UUID does not.
     */
    @SuppressLint("HardwareIds")
    fun resolveDeviceId(context: Context): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        if (!androidId.isNullOrBlank()) return androidId
        val storedId = SecuredPreference.getDeviceId()
        if (!storedId.isNullOrBlank()) return storedId
        return UUID.randomUUID().toString()
    }
}
