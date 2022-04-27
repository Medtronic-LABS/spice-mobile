package com.mdtlabs.ncd

import android.app.Application
import com.mdtlabs.ncd.appextensions.isDebug
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils
import com.mdtlabs.ncd.log.CrashReportingTree
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class NcdBaseApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        if (CommonUtils.isEmulator()) throw IllegalStateException()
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