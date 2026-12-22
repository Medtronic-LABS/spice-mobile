package org.medtroniclabs.uhis.workflow

import com.google.gson.JsonElement
import com.google.gson.JsonObject

/**
 * The name and icon the server publishes for a workflow tile or one of its sub-modules. A value is null when
 * the server left it out or sent it blank, so the app keeps its built-in one.
 */
data class TileLook(
    val englishLabel: String? = null,
    val banglaLabel: String? = null,
    val iconKey: String? = null,
) {
    /**
     * The published name for the user's language. Bangla users get the English name when there is no Bangla one;
     * null when neither is published.
     */
    fun label(translate: Boolean): String? = if (translate) banglaLabel ?: englishLabel else englishLabel
}

/**
 * The `tile` block of a workflow manifest:
 * `{"labels":{"en":..,"bn":..},"iconKey":..,"subModules":{"anc":{"labels":..,"iconKey":..}}}`.
 */
data class TileMetadata(
    private val workflow: TileLook = TileLook(),
    private val subModules: Map<String, TileLook> = emptyMap(),
) {
    /**
     * The look of [subModule], or of the workflow itself when [subModule] is null. A sub-module the server did
     * not describe returns null rather than the workflow's name, so an ANC tile is never renamed by accident.
     */
    fun look(subModule: String?): TileLook? = if (subModule == null) workflow else subModules[subModuleKey(subModule)]

    companion object {
        /**
         * Never throws: a missing or malformed block is null, and a malformed part of it is skipped, so the rest
         * of the manifest (roles, cards, rules) is still read.
         */
        fun parse(element: JsonElement?): TileMetadata? {
            val tile = element.asObjectOrNull() ?: return null
            val subModules = tile
                .get("subModules")
                .asObjectOrNull()
                ?.entrySet()
                ?.mapNotNull { (name, value) -> value.asObjectOrNull()?.let { subModuleKey(name) to look(it) } }
                ?.toMap()
                .orEmpty()
            return TileMetadata(look(tile), subModules)
        }

        private fun look(source: JsonObject): TileLook {
            val labels = source.get("labels").asObjectOrNull()
            return TileLook(
                englishLabel = labels?.get("en").asTextOrNull(),
                banglaLabel = labels?.get("bn").asTextOrNull(),
                iconKey = source.get("iconKey").asTextOrNull(),
            )
        }

        /**
         * One key per sub-module, whichever spelling the server or the app uses.
         */
        private fun subModuleKey(name: String): String =
            when (val key = name.lowercase()) {
                "pnc", "pncmother" -> "pncmother"
                "child", "pncchild", "childhoodvisit" -> "pncchild"
                else -> key
            }

        private fun JsonElement?.asObjectOrNull(): JsonObject? = this?.takeIf { it.isJsonObject }?.asJsonObject

        private fun JsonElement?.asTextOrNull(): String? =
            this
                ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
                ?.asString
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
    }
}
