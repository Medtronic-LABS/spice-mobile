package com.medtroniclabs.spice.common

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.medtroniclabs.spice.common.AppConstants.ANDROID
import com.medtroniclabs.spice.data.model.DeviceInfo

object DeviceInformation {
    fun getDeviceDetails(context: Context): DeviceInfo {
        return DeviceInfo(
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID),
            Build.MANUFACTURER,
            Build.MODEL,
            ANDROID,
            Build.VERSION.RELEASE
        )
    }

}