package com.medtroniclabs.spice.common

import com.medtroniclabs.spice.BuildConfig

object AppConstants {
    @kotlin.jvm.JvmStatic
    val SALT: String = BuildConfig.SALT

    @kotlin.jvm.JvmStatic
    val SHA_MAC = "HmacSHA512"

    val ANDROID = "Android"

    const val National_Id_Char_Length = 4
    const val National_Id_Phone_Length = 5
}