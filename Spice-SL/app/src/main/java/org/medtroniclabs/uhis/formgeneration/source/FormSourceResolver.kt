package org.medtroniclabs.uhis.formgeneration.source

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.medtroniclabs.uhis.db.entity.FormEntity

/**
 * What [FormSourceResolver] decided for one form.
 *
 * @property form the selected definition and its row metadata
 * @property source where [form] came from
 * @property fallbackReason why the server copy was not used, or null when it was not needed or was used
 */
data class ResolvedForm(
    val form: FormEntity,
    val source: FormSource,
    val fallbackReason: String? = null,
)

/**
 * Chooses between the server copy and the bundled copy of a form (UHIS-3404). Plain Kotlin, no Android types, so
 * it is unit-tested on the JVM; all I/O is passed in.
 *
 * The server copy is used only when the form is switched to the server and the copy is safe: it parses, has a
 * non-empty `formLayout`, and still has every field of the bundled copy with the same view type. A server copy
 * that has drifted, is missing, or is damaged never reaches the screen: the bundled copy is used instead and the
 * reason is reported, so a bad admin edit or a half-finished sync cannot break a form on the handset.
 */
object FormSourceResolver {
    private const val FORM_LAYOUT = "formLayout"

    /**
     * Resolves one form.
     *
     * @param formType the form type (see [FormSourcePolicy])
     * @param sourceOf where the form is meant to be read from
     * @param bundled reads the bundled copy; always available
     * @param server reads the cached form row from Room, or null when there is none
     * @param onFallback called with the key and the reason when the server copy is not used although the form is
     * switched to the server
     * @return the selected form row and where it came from
     */
    suspend fun resolve(
        formType: String,
        sourceOf: (String) -> FormSource,
        bundled: () -> String,
        server: suspend () -> FormEntity?,
        onFallback: (String, String) -> Unit = { _, _ -> },
    ): ResolvedForm {
        val bundledForm = FormEntity(id = 0, formInput = bundled(), formType = formType)
        if (sourceOf(formType) == FormSource.BUNDLED) return ResolvedForm(bundledForm, FormSource.BUNDLED)

        val serverForm = try {
            server()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            return fallback(formType, bundledForm, "server copy could not be read: ${e.javaClass.simpleName}", onFallback)
        }
        val problem = problemWith(serverForm?.formInput, bundledForm.formInput)
        return if (problem == null) {
            ResolvedForm(requireNotNull(serverForm), FormSource.SERVER)
        } else {
            fallback(formType, bundledForm, problem, onFallback)
        }
    }

    /**
     * Returns why the server copy cannot replace the bundled one, or null when it can.
     */
    internal fun problemWith(
        serverJson: String?,
        bundledJson: String,
    ): String? {
        if (serverJson.isNullOrBlank()) return "no server copy"
        val server = layoutOf(serverJson) ?: return "server copy is not a form (no formLayout list)"
        if (server.size() == 0) return "server copy has no fields"
        val bundled = layoutOf(bundledJson) ?: return null // nothing to compare with: trust the server copy
        val serverTypes = typesById(server)
        val missing = typesById(bundled).filterKeys { it !in serverTypes }.keys
        if (missing.isNotEmpty()) return "server copy is missing fields: ${missing.sorted().take(MAX_LISTED)}"
        val retyped = typesById(bundled).filter { (id, type) -> serverTypes[id] != type }.keys
        if (retyped.isNotEmpty()) return "server copy changes the view type of: ${retyped.sorted().take(MAX_LISTED)}"
        return null
    }

    private fun fallback(
        formType: String,
        bundledForm: FormEntity,
        reason: String,
        onFallback: (String, String) -> Unit,
    ): ResolvedForm {
        onFallback(formType, reason)
        return ResolvedForm(bundledForm, FormSource.BUNDLED, reason)
    }

    private fun layoutOf(json: String): JsonArray? =
        try {
            val root = JsonParser.parseString(json)
            if (root.isJsonObject) (root as JsonObject).get(FORM_LAYOUT)?.takeIf { it.isJsonArray }?.asJsonArray else null
        } catch (_: Exception) {
            null
        }

    private fun typesById(layout: JsonArray): Map<String, String?> =
        layout
            .filter { it.isJsonObject && it.asJsonObject.has("id") }
            .associate { entry ->
                val obj = entry.asJsonObject
                obj.get("id").asString to obj.get("viewType")?.takeIf { it.isJsonPrimitive }?.asString
            }

    private const val MAX_LISTED = 5
}
