package org.medtroniclabs.uhis.formgeneration.source

import android.content.res.AssetManager
import android.util.Log
import com.google.gson.Gson
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.formgeneration.model.FormResponse

/**
 * Reads a clinical form for the repositories: the server copy when the form is switched to the server and the
 * copy is safe, otherwise the bundled copy (UHIS-3404). The decision is made by [FormSourceResolver].
 */
object FormSourceLoader {
    private const val TAG = "FormSource"

    /**
     * Returns the selected form row. Bundled definitions use an in-memory row with no version.
     *
     * A fallback is logged and, once per form and reason in this process, sent to analytics with the
     * config version this phone has applied. The screen still renders the bundled copy.
     *
     * @param formType the form type in [FormSourcePolicy]
     * @param assetName the bundled asset, without `.json`
     * @param assets the app's assets
     * @param roomHelper where the server copy is kept
     * @param analyticsRepository where the fallback event is written; omitted only by tests
     * @return the definition and metadata of the selected form
     */
    suspend fun load(
        formType: String,
        assetName: String,
        assets: AssetManager,
        roomHelper: RoomHelper,
        analyticsRepository: AnalyticsRepository? = null,
    ): FormEntity {
        val resolved = FormSourceResolver.resolve(
            formType = formType,
            sourceOf = FormSourcePolicy::sourceOf,
            bundled = { CommonUtils.getStringFromAssets("$assetName.json", assets) },
            server = { roomHelper.getFormEntityOrNull(formType) },
            onFallback = { key, reason -> Log.w(TAG, "Form $key: using the bundled copy ($reason)") },
        )
        val reason = resolved.fallbackReason
        if (reason != null) {
            analyticsRepository?.reportFormBundledFallback(formType, reason)
        } else if (resolved.source == FormSource.SERVER) {
            Log.i(TAG, "Form $formType: using the server copy")
        }
        return resolved.form
    }
}

/**
 * Parses the definition and assigns the selected row's version directly to the response.
 * The form JSON remains unchanged; bundled rows have no server version.
 */
internal fun FormEntity.toFormResponse(): FormResponse = Gson().fromJson(formInput, FormResponse::class.java).copy(version = version)
