package org.medtroniclabs.uhis.network

import android.app.Activity
import android.view.View
import org.medtroniclabs.uhis.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stand-in for builds other than Dev.
 *
 * Those builds keep the URL from the build and show no editor, so no long-press listener is
 * registered and no override is ever stored.
 */
@Singleton
class ApiBaseUrlProvider @Inject constructor() {
    /**
     * Returns the URL from the build.
     */
    fun current(): String = BuildConfig.API_BASE_URL

    /**
     * Does nothing. Only the Dev build attaches the editor.
     */
    @Suppress("UNUSED_PARAMETER")
    fun attach(
        activity: Activity,
        view: View,
    ) = Unit
}
