package org.medtroniclabs.uhis.network

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.medtroniclabs.uhis.BuildConfig
import org.medtroniclabs.uhis.common.SecuredPreference
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.exitProcess

/**
 * Dev-only base URL override.
 *
 * A long-press on the login title saves a URL in [SecuredPreference] and restarts the app, so
 * Retrofit is built from it on the next launch. With nothing saved the app keeps using
 * `environment.properties` via [BuildConfig.API_BASE_URL].
 */
@Singleton
class ApiBaseUrlProvider @Inject constructor() {
    /**
     * Returns the saved Dev URL, or the URL from the build when none is saved.
     *
     * Read once when Retrofit is built. A saved value that Retrofit would reject is ignored
     * rather than passed on, so a bad entry can never stop the app from starting.
     */
    fun current(): String =
        try {
            normalize(SecuredPreference.getString(KEY)) ?: BuildConfig.API_BASE_URL
        } catch (exception: RuntimeException) {
            Timber.w(exception, "Preferences not ready, using the base URL from the build")
            BuildConfig.API_BASE_URL
        }

    /**
     * Opens the editor on a long-press of [view].
     */
    fun attach(
        activity: Activity,
        view: View,
    ) {
        view.setOnLongClickListener {
            showEditor(activity)
            true
        }
    }

    /**
     * Shows the active base URL and saves a new one.
     */
    private fun showEditor(activity: Activity) {
        val input = EditText(activity).apply {
            setText(current())
            setSelection(text?.length ?: 0)
            isSingleLine = true
            val padding = (20 * activity.resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
        }
        val dialog = AlertDialog
            .Builder(activity)
            .setTitle("Dev base URL")
            .setView(input)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = normalize(input.text?.toString())
                if (value == null) {
                    input.error = "Enter a valid http or https URL"
                    return@setOnClickListener
                }
                // Committed synchronously: restart() kills the process, which would otherwise
                // race the background flush that apply() relies on.
                SecuredPreference.putString(KEY, value, commit = true)
                dialog.dismiss()
                restart(activity)
            }
        }
        dialog.show()
    }

    /**
     * Returns [raw] as a URL Retrofit accepts, or null when it is not one.
     *
     * Only http and https parse, and the trailing slash Retrofit requires of a base URL is
     * added when it is missing.
     */
    private fun normalize(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        val url = value.toHttpUrlOrNull() ?: return null
        val normalized = url.toString()
        return if (normalized.endsWith("/")) normalized else "$normalized/"
    }

    /**
     * Relaunches the app in a new process.
     *
     * Retrofit is a Hilt singleton, so it lives as long as the process and a plain Activity
     * restart would keep serving the old base URL. Only ending the process rebuilds it.
     */
    private fun restart(activity: Activity) {
        val launchIntent = activity.packageManager
            .getLaunchIntentForPackage(activity.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (launchIntent == null) {
            Timber.w("No launch intent found, cannot restart automatically")
            return
        }
        activity.startActivity(launchIntent)
        activity.finish()
        exitProcess(0)
    }

    companion object {
        private const val KEY = "DEV_API_BASE_URL"
    }
}
