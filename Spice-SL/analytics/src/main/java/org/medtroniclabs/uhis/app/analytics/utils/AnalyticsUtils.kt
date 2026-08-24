package org.medtroniclabs.uhis.app.analytics.utils

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.medtroniclabs.uhis.app.analytics.model.ScreenDetails
import org.medtroniclabs.uhis.app.analytics.model.UserDetail
import org.medtroniclabs.uhis.app.analytics.upload.UploadWorker
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object AnalyticsUtils {
    private val uploadWorkConstraints: Constraints
        get() = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    // UPDATE: refreshes the full spec (interval, constraints, inputData incl. auth token) of an
    // existing registration on every app open - without interrupting a run/backoff wait already
    // in flight, and without needing a manual cancel step. Falls back to inserting fresh if
    // nothing is registered yet.
    fun schedulePeriodicUploadWork(
        context: Context,
        inputData: Data,
    ) {
        val periodicRequest =
            PeriodicWorkRequestBuilder<UploadWorker>(15, TimeUnit.MINUTES)
                .setInputData(inputData)
                .setInitialDelay(0, TimeUnit.SECONDS)
                .setConstraints(uploadWorkConstraints)
                .build()

        Timber.tag("Analytics").i("Periodic Request Added : ")
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            AnalyticsDefinedParams.UPLOAD_WORKER_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest,
        )
    }

    fun enqueueOneTimeUploadWork(
        context: Context,
        inputData: Data,
    ) {
        val uploadWorkRequest = OneTimeWorkRequest
            .Builder(UploadWorker::class.java)
            .setInputData(inputData)
            .setConstraints(uploadWorkConstraints)
            .build()
        WorkManager.getInstance(context).enqueue(uploadWorkRequest)
    }

    // One-time cleanup: pre-migration report files lived directly in filesDir root, filtered
    // by name since that directory is shared with the rest of the app. They've since moved to
    // their own subdirectory (UploadWorker's analyticsDirectory()) - anything still matching
    // this old naming convention at the root is a leftover from before that change.
    fun deleteLegacyAnalyticsFiles(context: Context) {
        context.filesDir
            .listFiles()
            ?.filter { it.isFile && it.name.contains("_analytics.json") }
            ?.forEach { file ->
                if (file.delete()) {
                    Timber.tag("Analytics").i("Deleted legacy analytics file: ${file.name}")
                } else {
                    Timber.tag("Analytics").w("Failed to delete legacy analytics file: ${file.name}")
                }
            }
    }

    fun mapToString(map: Map<String, Any?>): String = Gson().toJson(map)

    fun stringToMap(input: String): Map<String, Any> {
        val mapType = object : TypeToken<Map<String, Any>>() {}.type
        return Gson().fromJson(input, mapType)
    }

    fun getCurrentDateTimeInUTC(): String {
        val currentTime = System.currentTimeMillis()
        val dateFormat =
            SimpleDateFormat(AnalyticsDefinedParams.YYYYMMDDHHMMSS, Locale.getDefault())
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        return dateFormat.format(currentTime)
    }

    fun getAnalyticsFileName(ids: String): String {
        val strBuilder = StringBuilder()
        val currentTime = System.currentTimeMillis()
        val dateFormat = SimpleDateFormat("yyyy_MM_dd_HH_mm_ss", Locale.getDefault())
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        strBuilder.append(dateFormat.format(currentTime))
        strBuilder.append("_")
        strBuilder.append(ids)
        strBuilder.append("_")
        strBuilder.append("analytics.json")
        return strBuilder.toString()
    }

    fun createEventParameter(
        startTime: String? = null,
        eventType: String? = null,
        exitReason: String? = null,
        isCompleted: String? = null,
        apiId: Int? = null,
        sessionId: String? = null,
        userJourney: ScreenDetails? = null,
        endTime: String? = getCurrentDateTimeInLocalTime(),
    ): Map<String, Any?> =
        mutableMapOf(
            AnalyticsDefinedParams.START_TIME to startTime,
            AnalyticsDefinedParams.END_TIME to endTime,
            AnalyticsDefinedParams.EVENT_TYPE to eventType,
            AnalyticsDefinedParams.IS_COMPLETED to isCompleted,
            AnalyticsDefinedParams.EXIT_REASON to exitReason,
            AnalyticsDefinedParams.API_ID to apiId,
            AnalyticsDefinedParams.SESSION_ID to sessionId,
            AnalyticsDefinedParams.USER_JOURNEY to userJourney,
        )

    fun UserDetail.updateUserIdIfEmpty(userId: String): String =
        this.userId.ifEmpty {
            this.userId = userId
            userId
        }

    fun getCurrentDateTimeInLocalTime(): String {
        val currentTime = System.currentTimeMillis()
        val dateFormat =
            SimpleDateFormat(AnalyticsDefinedParams.YYYYMMDDHHMMSS, Locale.getDefault())
        return dateFormat.format(currentTime)
    }

    fun UserDetail.getAppVersion(versionName: String): String =
        this.appVersion.ifEmpty {
            this.appVersion = versionName
            versionName
        }
}
