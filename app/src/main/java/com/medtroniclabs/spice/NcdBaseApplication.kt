package com.medtroniclabs.spice

import android.app.Application
import com.medtroniclabs.spice.appextensions.isDebug
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.log.CrashReportingTree
import dagger.hilt.android.HiltAndroidApp
import net.sqlcipher.BuildConfig
import timber.log.Timber

@HiltAndroidApp
class NcdBaseApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        if (CommonUtils.isEmulator() && BuildConfig.FLAVOR != "development") throw IllegalStateException()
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


}