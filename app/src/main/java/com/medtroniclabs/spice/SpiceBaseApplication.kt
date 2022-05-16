package com.medtroniclabs.spice

import android.app.Application
import android.os.Build
import android.util.Base64
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.safetynet.SafetyNet
import com.medtroniclabs.spice.appextensions.isDebug
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.log.CrashReportingTree
import dagger.hilt.android.HiltAndroidApp
import org.json.JSONException
import org.json.JSONObject
import timber.log.Timber
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.security.SecureRandom

@HiltAndroidApp
class SpiceBaseApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.FLAVOR != "development") {
            if (CommonUtils.isEmulator() || isDeviceRooted()) {
                throw IllegalStateException()
            } else {
                if (GoogleApiAvailability.getInstance()
                        .isGooglePlayServicesAvailable(applicationContext) == ConnectionResult.SUCCESS
                ) {
                    isRootedDevice { isRooted ->
                        if (isRooted) {
                            throw IllegalStateException()
                        }
                    }
                } else {
                    throw IllegalStateException()
                }
            }
            if (CommonUtils.isEmulator()) throw IllegalStateException()
        }
        initTimber()
        initPreference()
    }

    /**
     * method to print debug and release logs
     */
    private fun initTimber() {
        isDebug { debug ->
            if (debug)
                Timber.plant(Timber.DebugTree())
            else
                Timber.plant(CrashReportingTree())
        }
    }

    /**
     * method to initialize preference
     */
    private fun initPreference() {
        SecuredPreference
            .Builder()
            .build(packageName, applicationContext)
    }

    private fun isRootedDevice(isRootedDevice: ((isRooted: Boolean) -> Unit)) {
        SafetyNet.getClient(this).attest(generateOnce(), "REMOVED")
            .addOnSuccessListener { response ->
                val jwsResponse: String = decodeJws(response.jwsResult)
                try {
                    val attestationResponse = JSONObject(jwsResponse)
                    val ctsProfileMatch = attestationResponse.getBoolean("ctsProfileMatch")
                    val basicIntegrity = attestationResponse.getBoolean("basicIntegrity")
                    isRootedDevice.invoke(!ctsProfileMatch || !basicIntegrity)
                } catch (e: JSONException) {
                    e.printStackTrace()
                    isRootedDevice.invoke(false)
                }
            }
    }

    private fun decodeJws(jwsResult: String?): String {
        if (jwsResult == null) {
            return ""
        }
        val jwtParts = jwsResult.split(".")
        return if (jwtParts.size == 3) {
            String(Base64.decode(jwtParts[1], Base64.DEFAULT))
        } else {
            ""
        }
    }


    private fun generateOnce(): ByteArray {
        val nonce = ByteArray(16)
        SecureRandom().nextBytes(nonce)
        return nonce
    }

    private fun isDeviceRooted(): Boolean {
        return checkRootMethod1() || checkRootMethod2() || checkRootMethod3()
    }

    private fun checkRootMethod1(): Boolean {
        val buildTags = Build.TAGS
        return buildTags != null && buildTags.contains("test-keys")
    }

    private fun checkRootMethod2(): Boolean {
        val paths = arrayOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su"
        )
        for (path in paths) {
            if (File(path).exists()) return true
        }
        return false
    }

    private fun checkRootMethod3(): Boolean {
        var process: Process? = null
        return try {
            process = Runtime.getRuntime().exec(arrayOf("/system/xbin/which", "su"))
            val `in` = BufferedReader(InputStreamReader(process.inputStream))
            `in`.readLine() != null
        } catch (t: Throwable) {
            false
        } finally {
            process?.destroy()
        }
    }


}