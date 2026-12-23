package org.medtroniclabs.uhis.formgeneration.source

import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.repo.ConfigVersionStore

/**
 * Sends one analytics event per form and reason in this process when the server copy is not used.
 *
 * The log line is written on every fallback. The event is not: a form opened many times on one
 * phone should not fill the upload with the same reason.
 *
 * @param formType the form that fell back
 * @param reason why the server copy was not used
 */
suspend fun AnalyticsRepository.reportFormBundledFallback(
    formType: String,
    reason: String,
) {
    if (!FormFallbackReport.shouldSend(formType, reason)) return
    logEvent(
        eventName = AnalyticsDefinedParams.FORM_BUNDLED_FALLBACK,
        isCompleted = false,
        additionalParams = formFallbackParams(formType, reason, ConfigVersionStore.get()),
    )
}

internal object FormFallbackReport {
    private val sent = mutableSetOf<String>()

    /**
     * @return true the first time this process sees this form and reason
     */
    fun shouldSend(
        formType: String,
        reason: String,
    ): Boolean = synchronized(sent) { sent.add("$formType\u0000$reason") }

    fun reset() {
        synchronized(sent) { sent.clear() }
    }
}

internal fun formFallbackParams(
    formType: String,
    reason: String,
    appliedConfigVersion: Long?,
): Map<String, Any?> =
    mapOf(
        AnalyticsDefinedParams.FORM_KEY to formType,
        AnalyticsDefinedParams.FORM_FALLBACK_REASON to reason,
        AnalyticsDefinedParams.APPLIED_CONFIG_VERSION to appliedConfigVersion,
    )
