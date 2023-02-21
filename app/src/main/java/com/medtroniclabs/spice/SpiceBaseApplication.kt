package com.medtroniclabs.spice

import ai.causalfoundry.android.sdk.core.builders.CFLog
import android.app.Application
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.medtroniclabs.spice.appextensions.isDebug
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.log.CrashReportingTree
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class SpiceBaseApplication : Application(), LifecycleEventObserver {

    override fun onCreate() {
        super.onCreate()
        initTimber()
        initPreference()

        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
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

    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
        CFLog.Builder().init(this)
            .setLifecycleEvent(event)
            .build()
    }
}