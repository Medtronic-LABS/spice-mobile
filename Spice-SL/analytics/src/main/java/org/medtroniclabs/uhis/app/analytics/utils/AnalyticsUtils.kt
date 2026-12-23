package org.medtroniclabs.uhis.app.analytics.utils

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.medtroniclabs.uhis.app.analytics.model.AppAnalyticDetail
import org.medtroniclabs.uhis.app.analytics.upload.UploadWorker
import timber.log.Timber
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.DecimalStyle
import java.time.format.ResolverStyle
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object AnalyticsUtils {
    private val UTC_FORMAT: DateTimeFormatter =
        DateTimeFormatter
            .ofPattern("uuuu-MM-dd HH:mm:ss")
            .withLocale(Locale.ENGLISH)
            .withDecimalStyle(DecimalStyle.STANDARD)
            .withZone(ZoneOffset.UTC)
            .withResolverStyle(ResolverStyle.STRICT)

    private val uploadWorkConstraints: Constraints
        get() = Constraints
            .Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

    // UPDATE: refreshes the full spec (interval, constraints, inputData) of an existing
    // registration on every app open - without interrupting a run/backoff wait already
    // in flight, and without needing a manual cancel step. Falls back to inserting fresh if
    // nothing is registered yet.
    fun schedulePeriodicUploadWork(
        context: Context,
        inputData: Data,
    ) {
        val periodicRequest =
            PeriodicWorkRequestBuilder<UploadWorker>(
                AnalyticsDefinedParams.PERIODIC_UPLOAD_INTERVAL_HOURS,
                TimeUnit.HOURS,
            ).setInputData(inputData)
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

    // KEEP: if a flush is already pending/running (e.g. rapid background/foreground switches),
    // this just no-ops instead of stacking up redundant upload attempts.
    // The initial delay lets those short trips share one run. The worker still decides
    // whether the waiting events are worth a new file.
    // immediate is the non-prod Upload Log tap: no delay, and it replaces a pending flush.
    fun enqueueOneTimeUploadWork(
        context: Context,
        inputData: Data,
        immediate: Boolean = false,
    ) {
        val requestData = if (immediate) {
            Data
                .Builder()
                .putAll(inputData)
                .putBoolean(AnalyticsDefinedParams.FORCE_UPLOAD, true)
                .build()
        } else {
            inputData
        }
        val requestBuilder = OneTimeWorkRequest
            .Builder(UploadWorker::class.java)
            .setInputData(requestData)
            .setConstraints(uploadWorkConstraints)
        if (!immediate) {
            requestBuilder.setInitialDelay(
                AnalyticsDefinedParams.ONE_TIME_UPLOAD_INITIAL_DELAY_MINUTES,
                TimeUnit.MINUTES,
            )
        }
        WorkManager.getInstance(context).enqueueUniqueWork(
            AnalyticsDefinedParams.UPLOAD_WORKER_FLUSH_NAME,
            if (immediate) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            requestBuilder.build(),
        )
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

    /**
     * UTC instant as ASCII `2026-09-01 07:59:18`.
     * The phone language does not change the digits.
     */
    fun getCurrentDateTimeInUTC(instant: Instant = Instant.now()): String = UTC_FORMAT.format(instant)

    /**
     * Minutes east of UTC for [zone] at [instant].
     * India is +330. New York standard time is -300.
     */
    fun utcOffsetMinutes(
        zone: ZoneId,
        instant: Instant,
    ): Int = zone.rules.getOffset(instant).totalSeconds / 60

    /**
     * Millis for a `createdAt` value.
     * Expects UTC `yyyy-MM-dd HH:mm:ss`.
     * Bengali digits and any other unreadable text return null. No zone is guessed.
     */
    fun parseCreatedAtUtcMillis(createdAt: String): Long? {
        if (createdAt.isBlank()) return null
        return try {
            UTC_FORMAT.parse(createdAt, Instant::from).toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun getAnalyticsFileName(ids: String): String {
        val dateFormat = SimpleDateFormat("yyyy_MM_dd_HH_mm_ss", Locale.ENGLISH)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        return "${dateFormat.format(System.currentTimeMillis())}_${ids}_analytics.json.gz"
    }

    /**
     * Builds the event parameter map.
     * [zone] and [instant] are read here, when the event is saved.
     * Upload does not read the phone zone again.
     * Pass [endTime] as null when the event has no end, such as a journey step.
     */
    fun createEventParameter(
        startTime: String? = null,
        eventType: String? = null,
        isCompleted: String? = null,
        userJourney: String? = null,
        zone: ZoneId = ZoneId.systemDefault(),
        instant: Instant = Instant.now(),
        endTime: String? = getCurrentDateTimeInUTC(instant),
    ): Map<String, Any?> =
        mutableMapOf(
            AnalyticsDefinedParams.START_TIME to startTime,
            AnalyticsDefinedParams.END_TIME to endTime,
            AnalyticsDefinedParams.EVENT_TYPE to eventType,
            AnalyticsDefinedParams.IS_COMPLETED to isCompleted,
            AnalyticsDefinedParams.USER_JOURNEY to userJourney,
            AnalyticsDefinedParams.DEVICE_TIME_ZONE to zone.id,
            AnalyticsDefinedParams.UTC_OFFSET_MINUTES to utcOffsetMinutes(zone, instant),
        )

    /**
     * Phone-local wall time, `yyyy-MM-dd HH:mm:ss`.
     * Follow-up start timing stores this. Analytics events use [getCurrentDateTimeInUTC].
     */
    fun getCurrentDateTimeInLocalTime(): String {
        val currentTime = System.currentTimeMillis()
        val dateFormat =
            SimpleDateFormat(AnalyticsDefinedParams.YYYYMMDDHHMMSS, Locale.ENGLISH)
        return dateFormat.format(currentTime)
    }

    fun AppAnalyticDetail.setAppVersion(versionName: String): String =
        this.appVersion.ifEmpty {
            this.appVersion = versionName
            versionName
        }
}
