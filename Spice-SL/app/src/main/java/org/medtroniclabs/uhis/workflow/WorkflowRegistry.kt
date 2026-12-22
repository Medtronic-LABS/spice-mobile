package org.medtroniclabs.uhis.workflow

import com.google.gson.JsonParser
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Role codes used in a workflow manifest. A code this app does not know is ignored (additive-only rule). */
enum class WorkflowRole {
    SK,
    FO_PO,
    CHCP,
    NURSE,
    ;

    companion object {
        /** Nurse is the community role that is none of the other three. */
        fun of(
            isSk: Boolean,
            isFoOrPo: Boolean,
            isChcp: Boolean,
        ): WorkflowRole =
            when {
                isSk -> SK
                isFoOrPo -> FO_PO
                isChcp -> CHCP
                else -> NURSE
            }
    }
}

/**
 * What a workflow owns on the handset, parsed from its manifest (see UHIS-3213 for the seed). Dashboard cards
 * and list filters are read by later stories; the tile roles decide which role gets the workflow.
 */
data class WorkflowCapabilities(
    val slug: String,
    val tileRoles: Set<WorkflowRole>,
    val dashboardRoles: Set<WorkflowRole>,
    val listFilterRoles: Set<WorkflowRole>,
    val dashboardGroup: String?,
    val dashboardCardIds: List<String>,
    val listFilters: List<String>,
    val rules: WorkflowRules = WorkflowRules(),
    val tile: TileMetadata? = null,
)

/**
 * The workflows enabled for this user and what each one owns, refreshed whenever the clinical workflows are
 * saved. A workflow without a manifest (an older server) is still enabled, with no capabilities.
 */
object WorkflowRegistry {
    private class State(
        val slugs: Set<String>,
        val capabilities: Map<String, WorkflowCapabilities>,
        val manifestsEnabled: Boolean,
    )

    @Volatile
    private var state: State? = null

    private val loadMutex = Mutex()

    /**
     * Restores saved configuration before a cold-start consumer evaluates any workflow rules.
     * Concurrent entry points share one read; a newer config refresh wins over an in-flight read.
     */
    suspend fun ensureLoaded(load: suspend () -> Pair<Collection<Pair<String?, String?>>, Boolean>) {
        if (isLoaded) return
        loadMutex.withLock {
            if (isLoaded) return
            val (workflows, manifestsProvided) = load()
            synchronized(this) {
                if (!isLoaded) refresh(workflows, manifestsProvided)
            }
        }
    }

    /** False until the first [refresh]; callers that need the registry load it from Room when this is false. */
    val isLoaded: Boolean get() = state != null

    /**
     * Replaces the registry with [workflows] as (workflowName, manifest JSON or null).
     *
     * [manifestsProvided] is true when the server answered with a manifest list at all, even an empty one. That
     * is what tells "manifest-enabled setup where every workflow is switched off" (no cards, no workflow
     * filters) apart from "older server without manifests" (built-in rules). A workflow that carries a usable
     * manifest also turns manifest mode on, so a caller that cannot know the first fact still gets the second.
     */
    @Synchronized
    fun refresh(
        workflows: Collection<Pair<String?, String?>>,
        manifestsProvided: Boolean = false,
    ) {
        val caps = mutableMapOf<String, WorkflowCapabilities>()
        val slugs = mutableSetOf<String>()
        workflows.forEach { (name, manifest) ->
            val slug = name?.lowercase() ?: return@forEach
            slugs += slug
            parse(manifest)?.let { caps[slug] = it }
        }
        state = State(slugs, caps, manifestsEnabled = manifestsProvided || caps.isNotEmpty())
    }

    fun isEnabled(slug: String): Boolean = state?.slugs?.contains(slug.lowercase()) == true

    fun capabilities(slug: String): WorkflowCapabilities? = state?.capabilities?.get(slug.lowercase())

    /**
     * True when the gates must follow the manifests: the server sends them, so an empty [enabledCapabilities]
     * means "nothing is enabled" and not "use the built-in rules". False for an older server and until the
     * registry is loaded.
     */
    fun usesManifests(): Boolean = state?.manifestsEnabled == true

    /** The manifests of the enabled workflows; empty when none is enabled or none came with a manifest. */
    fun enabledCapabilities(): List<WorkflowCapabilities> =
        state
            ?.capabilities
            ?.values
            ?.toList()
            .orEmpty()

    @Synchronized
    fun clear() {
        state = null
    }

    /** Null when [json] is absent or not a manifest object, so the caller falls back to the built-in rules. */
    fun parse(json: String?): WorkflowCapabilities? {
        if (json.isNullOrBlank()) return null
        return try {
            val root = JsonParser.parseString(json).asJsonObject
            val roles = root.getAsJsonObject("roles")
            val dashboard = root.getAsJsonObject("dashboard")
            WorkflowCapabilities(
                slug = root.get("slug").asString,
                tileRoles = roles.roles("tile"),
                dashboardRoles = roles.roles("dashboard"),
                listFilterRoles = roles.roles("listFilters"),
                dashboardGroup = dashboard?.get("group")?.takeIf { !it.isJsonNull }?.asString,
                dashboardCardIds = dashboard?.getAsJsonArray("cardIds")?.map { it.asString }.orEmpty(),
                listFilters = root.getAsJsonArray("listFilters")?.map { it.asString }.orEmpty(),
                rules = VisitRules.parse(root.get("rules")?.takeIf { it.isJsonObject }?.asJsonObject),
                tile = TileMetadata.parse(root.get("tile")),
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun com.google.gson.JsonObject.roles(surface: String): Set<WorkflowRole> =
        getAsJsonArray(surface)
            ?.mapNotNull { code -> WorkflowRole.entries.firstOrNull { it.name == code.asString } }
            ?.toSet()
            .orEmpty()
}
