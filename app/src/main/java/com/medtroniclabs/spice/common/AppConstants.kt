package com.medtroniclabs.spice.common

import com.medtroniclabs.spice.BuildConfig

object AppConstants {
    @kotlin.jvm.JvmStatic
    val SALT: String = BuildConfig.SALT

    @kotlin.jvm.JvmStatic
    val SHA_MAC = "HmacSHA512"

    val ANDROID = "Android"
    val APP_UPDATE_ERROR_CODE = 400
    val APP_UPDATE = "AppUpdate"
    const val National_Id_Char_Length = 4
    const val National_Id_Phone_Length = 5

    const val DecryptionKey = "REMOVED"
    const val VerificationKey =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEeKeugqQ6CChjbmeAflr4v+UQwr+VIP33U4MFi8UB9d+XaCzSh85zRAY921lJhbySbJlN2w0DwOaycIT0cuBDlw=="
    const val SPICE_MOBILE = "spice mobile"
}