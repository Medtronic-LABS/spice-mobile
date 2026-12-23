package org.medtroniclabs.uhis.repo

import org.medtroniclabs.uhis.common.SecuredPreference

/**
 * Part of the synced data a remote resync makes the device delete and download again. Every scope
 * also resets the levels below it (households → members → assessment history → pregnancy/child
 * details), so the entries are ordered from the top of that chain and the wider of two scopes is
 * the smaller one.
 *
 * [FOLLOW_UPS] stands outside that chain: follow-ups and their calls hold only server ids, so
 * resetting households or members leaves them valid, and only this scope deletes them. Like every
 * scope it also resets assessment history.
 *
 * [removedWatermarks] are the last-sync keys removed so the scoped entities are fetched in full.
 * [SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED] goes with them because an entity whose own
 * key is missing falls back to it; follow-ups have no such fallback. Assessment history has no key
 * of its own: the login download already asks for all of it.
 */
enum class ResyncScope(
    val removedWatermarks: List<SecuredPreference.EnvironmentKey>,
) {
    HOUSEHOLDS(
        listOf(
            SecuredPreference.EnvironmentKey.HOUSEHOLDS_LAST_SYNCED,
            SecuredPreference.EnvironmentKey.MEMBERS_LAST_SYNCED,
            SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED,
        ),
    ),
    MEMBERS(
        listOf(
            SecuredPreference.EnvironmentKey.MEMBERS_LAST_SYNCED,
            SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED,
        ),
    ),
    FOLLOW_UPS(listOf(SecuredPreference.EnvironmentKey.FOLLOW_UPS_LAST_SYNCED_V2)),
    ASSESSMENT_HISTORY(emptyList()),
    ;

    companion object {
        /**
         * Scope named [name], or null when it is missing or unknown.
         */
        fun fromName(name: String?): ResyncScope? = entries.firstOrNull { it.name == name }
    }
}
