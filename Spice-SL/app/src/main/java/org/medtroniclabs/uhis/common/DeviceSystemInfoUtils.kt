package org.medtroniclabs.uhis.common

import android.app.ActivityManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import android.util.DisplayMetrics
import android.view.Display
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import timber.log.Timber
import java.io.File
import java.util.Locale

object DeviceSystemInfoUtils {
    private const val REQUIRED_FREE_STORAGE_BYTES = 200L * 1024L * 1024L

    /**
     * True when free space is under the 200 MB this app needs to keep saving data.
     * Returns false if storage cannot be read, so login is not blocked.
     */
    fun isFreeStorageBelowRequired(): Boolean =
        try {
            val statFs = StatFs(Environment.getDataDirectory().path)
            statFs.availableBytes < REQUIRED_FREE_STORAGE_BYTES
        } catch (e: Exception) {
            Timber.tag("UhisApp").w(e, "Unable to read free storage")
            false
        }

    /**
     * Reads device storage, RAM, and identity fields for the device_system_info event.
     * Missing values are omitted instead of failing the whole event.
     */
    fun collectParams(context: Context): Map<String, Any?> {
        val params = mutableMapOf<String, Any?>()
        putMetric("device storage") {
            val statFs = StatFs(Environment.getDataDirectory().path)
            params[AnalyticsDefinedParams.TOTAL_DEVICE_STORAGE] = formatBytesAsMb(statFs.totalBytes)
            params[AnalyticsDefinedParams.AVAILABLE_DEVICE_STORAGE] =
                formatBytesAsMb(statFs.availableBytes)
        }
        putMetric("app storage") {
            params[AnalyticsDefinedParams.APP_STORAGE] =
                formatBytesAsMb(currentAppStorageBytes(context))
        }
        putMetric("RAM") {
            val memoryInfo = ActivityManager.MemoryInfo()
            val activityManager =
                context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (activityManager != null) {
                activityManager.getMemoryInfo(memoryInfo)
                params[AnalyticsDefinedParams.TOTAL_RAM] = formatBytesAsMb(memoryInfo.totalMem)
                val usedRam = (memoryInfo.totalMem - memoryInfo.availMem).coerceAtLeast(0L)
                params[AnalyticsDefinedParams.USED_RAM] = formatBytesAsMb(usedRam)
            }
        }
        putMetric("device identity") {
            params[AnalyticsDefinedParams.DEVICE_MANUFACTURER] = Build.MANUFACTURER
            params[AnalyticsDefinedParams.DEVICE_MODEL] = Build.MODEL
            params[AnalyticsDefinedParams.OS_VERSION] =
                "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
        }
        putMetric("screen info") {
            params[AnalyticsDefinedParams.SCREEN_INFO] = physicalScreenInfo(context)
        }
        return params
    }

    /**
     * Runs one metric collector and skips it if it fails, so other metrics still log.
     */
    private fun putMetric(
        metric: String,
        block: () -> Unit,
    ) {
        try {
            block()
        } catch (e: Exception) {
            Timber.tag("Analytics").w(e, "Unable to read %s", metric)
        }
    }

    /**
     * Physical default-display size, not the current app window (split-screen / multi-window).
     */
    private fun physicalScreenInfo(context: Context): String {
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        display.getRealMetrics(metrics)
        return "${metrics.widthPixels}x${metrics.heightPixels} densityDpi=${metrics.densityDpi}"
    }

    /**
     * Storage used by this app only (APK + data + cache), in bytes.
     */
    private fun currentAppStorageBytes(context: Context): Long {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val storageStatsManager = context.getSystemService(StorageStatsManager::class.java)
                val stats = storageStatsManager.queryStatsForUid(
                    StorageManager.UUID_DEFAULT,
                    Process.myUid(),
                )
                return stats.appBytes + stats.dataBytes + stats.cacheBytes
            } catch (e: Exception) {
                Timber.tag("SpiceApp").w(e, "StorageStatsManager unavailable, using directory sizes")
            }
        }
        var total = 0L
        total += directorySizeBytes(context.filesDir)
        total += directorySizeBytes(context.cacheDir)
        total += directorySizeBytes(context.codeCacheDir)
        total += directorySizeBytes(context.externalCacheDir)
        context.getExternalFilesDir(null)?.let { total += directorySizeBytes(it) }
        context.applicationInfo.sourceDir?.let { path ->
            val apk = File(path)
            if (apk.exists()) {
                total += apk.length()
            }
        }
        return total
    }

    private fun directorySizeBytes(directory: File?): Long {
        if (directory == null || !directory.exists()) return 0L
        return directory.walkTopDown().sumOf { file ->
            if (file.isFile) file.length() else 0L
        }
    }

    private fun formatBytesAsMb(bytes: Long): String = String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
}
