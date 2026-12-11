package org.medtroniclabs.uhis

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.google.gson.Gson
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.model.AppAnalyticDetail
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsUtils
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsUtils.setAppVersion
import org.medtroniclabs.uhis.appextensions.isDebug
import org.medtroniclabs.uhis.common.AnalyticsInputDataFactory
import org.medtroniclabs.uhis.common.DeviceSystemInfoUtils
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.log.CrashReportingTree
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject

const val ACTIVITY_LIFECYCLE = "ActivityLifeCycle"
const val FRAGMENT_LIFECYCLE = "FragmentLifecycle"

@HiltAndroidApp
class SpiceBaseApplication : Application(), Configuration.Provider {
    @Inject
    lateinit var hiltWorkerFactory: HiltWorkerFactory

    @Inject
    lateinit var analyticsRepository: AnalyticsRepository

    @Inject
    lateinit var gson: Gson

    @Inject
    lateinit var analyticsInputDataFactory: AnalyticsInputDataFactory

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var activityCount = 0

    private val fragmentCallbacks =
        ActivityFragmentCallbackRegistry<Activity, FragmentManager.FragmentLifecycleCallbacks>()

    override fun onCreate() {
        super.onCreate()
        initTimber()
        initPreference()
        // Set here rather than only from an Activity: WorkManager starts this process in the
        // background with no UI, and UploadWorker serializes AppAnalyticDetail.appVersion into
        // every report. onCreate runs on every process start, so the field is never empty by the
        // time a report is written (UHIS-3045).
        AppAnalyticDetail.setAppVersion(BuildConfig.VERSION_NAME)
        startUserJourneySession()
        logAppLaunchEvent()
        handleAppForeground()
        AnalyticsUtils.deleteLegacyAnalyticsFiles(applicationContext)
    }

    /**
     * Fires a single device_system_info analytics event for this process start.
     */
    private fun logAppLaunchEvent() {
        appScope.launch {
            val params = DeviceSystemInfoUtils.collectParams(this@SpiceBaseApplication)
            analyticsRepository.logEvent(
                eventName = AnalyticsDefinedParams.DEVICE_SYSTEM_INFO,
                additionalParams = params,
            )
        }
    }

    /** Queues an analytics event on the application scope so it survives activity teardown. */
    fun logAnalyticsEvent(eventName: String) {
        appScope.launch {
            analyticsRepository.logEvent(eventName)
        }
    }

    /** Queues a user-journey event on the application scope so it survives activity teardown. */
    fun logUserJourney(userJourney: String) {
        appScope.launch {
            analyticsRepository.insertUserJourney(userJourney)
        }
    }

    private fun logActivityState(
        activity: Activity,
        state: String,
    ) {
        Timber
            .tag(ACTIVITY_LIFECYCLE)
            .d("$state : ${activity.javaClass.name} ${activity.hashCode()}")
    }

    private fun logFragmentState(
        activity: Activity,
        fragment: Fragment,
        state: String,
    ) {
        Timber
            .tag(FRAGMENT_LIFECYCLE)
            .d("$state : ${fragment.javaClass.name} ${fragment.hashCode()} in ${activity.javaClass.name} ${activity.hashCode()}")
    }

    private fun handleAppForeground() {
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                logActivityState(activity, "onActivityStarted")
                activityCount++
                if (activityCount == 1) {
                    val backgroundTime = SecuredPreference.getLong(
                        SecuredPreference.EnvironmentKey.BACKGROUNDTIMESTAMP.name,
                        0L,
                    )
                    val currentTime = System.currentTimeMillis()
                    if (backgroundTime != 0L) {
                        val diffInMinutes = (currentTime - backgroundTime) / (1000 * 60)
                        if (diffInMinutes >= 2) {
                            SecuredPreference.putLong(
                                SecuredPreference.EnvironmentKey.BACKGROUNDTIMESTAMP.name,
                                0L,
                            )
                            startUserJourneySession()
                        }
                    }
                }
            }

            override fun onActivityStopped(activity: Activity) {
                logActivityState(activity, "onActivityStopped")
                activityCount--
                if (activityCount == 0) {
                    // App has gone to background
                    Timber.tag("SpiceApp").d("🌙 App in BACKGROUND")
                    SecuredPreference.putLong(
                        SecuredPreference.EnvironmentKey.BACKGROUNDTIMESTAMP.name,
                        System.currentTimeMillis(),
                    )
                    // End session tracking, etc.
                    flushAnalyticsIfLoggedIn()
                }
            }

            // Other lifecycle methods — no-op
            override fun onActivityCreated(
                activity: Activity,
                savedInstanceState: Bundle?,
            ) {
                logActivityState(activity, "onActivityCreated")
                registerFragmentLifecycleCallbacks(activity as? AppCompatActivity)
            }

            override fun onActivityResumed(activity: Activity) {}

            override fun onActivityPaused(activity: Activity) {}

            override fun onActivitySaveInstanceState(
                activity: Activity,
                outState: Bundle,
            ) {}

            override fun onActivityDestroyed(activity: Activity) {
                logActivityState(activity, "onActivityDestroyed")
                unRegisterFragmentLifecycleCallbacks(activity as? AppCompatActivity)
            }
        })
    }

    // Opportunistic flush so queued events reach the server sooner than the 4-hour periodic
    // worker would - additive to it, not a replacement (see AnalyticsUtils.enqueueOneTimeUploadWork's
    // KEEP policy, which no-ops if a flush is already pending/running).
    private fun flushAnalyticsIfLoggedIn() {
        if (SecuredPreference.getString(SecuredPreference.EnvironmentKey.TOKEN.toString()).isNullOrEmpty()) return
        AnalyticsUtils.enqueueOneTimeUploadWork(applicationContext, analyticsInputDataFactory.build())
    }

    private fun registerFragmentLifecycleCallbacks(activity: AppCompatActivity?) {
        activity ?: return
        val listener = object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentViewCreated(
                fm: FragmentManager,
                fragment: Fragment,
                v: View,
                savedInstanceState: Bundle?,
            ) {
                super.onFragmentViewCreated(fm, fragment, v, savedInstanceState)
                logFragmentState(activity, fragment, "onFragmentViewCreated")
            }

            override fun onFragmentViewDestroyed(
                fm: FragmentManager,
                fragment: Fragment,
            ) {
                super.onFragmentViewDestroyed(fm, fragment)
                logFragmentState(activity, fragment, "onFragmentViewDestroyed")
            }
        }
        activity.supportFragmentManager.registerFragmentLifecycleCallbacks(listener, true)
        fragmentCallbacks.add(activity, listener)
    }

    private fun unRegisterFragmentLifecycleCallbacks(activity: AppCompatActivity?) {
        activity ?: return
        val listener = fragmentCallbacks.get(activity) ?: return
        activity.supportFragmentManager.unregisterFragmentLifecycleCallbacks(listener)
    }

    /**
     * method to initialize preference
     */
    private fun initPreference() {
        SecuredPreference
            .build(packageName, applicationContext, gson)
    }

    /**
     * method to print debug and release logs
     */
    private fun initTimber() {
        isDebug { debug ->
            if (debug) {
                Timber.plant(Timber.DebugTree())
            } else {
                Timber.plant(CrashReportingTree())
            }
        }
    }

    private fun startUserJourneySession() {
        AppAnalyticDetail.sessionId = UUID.randomUUID().toString()
        SecuredPreference.putString(AnalyticsDefinedParams.SESSION_ID, AppAnalyticDetail.sessionId)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(hiltWorkerFactory).build()
}
