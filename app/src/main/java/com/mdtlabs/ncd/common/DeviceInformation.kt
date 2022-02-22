package com.mdtlabs.ncd.common

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.mdtlabs.ncd.common.AppConstants.ANDROID
import com.mdtlabs.ncd.data.model.DeviceInfo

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