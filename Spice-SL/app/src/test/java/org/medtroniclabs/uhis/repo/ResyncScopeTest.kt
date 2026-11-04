package org.medtroniclabs.uhis.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.common.SecuredPreference.EnvironmentKey

class ResyncScopeTest {
    @Test
    fun fromName_matchesBackendValues() {
        assertEquals(ResyncScope.HOUSEHOLDS, ResyncScope.fromName("HOUSEHOLDS"))
        assertEquals(ResyncScope.MEMBERS, ResyncScope.fromName("MEMBERS"))
        assertEquals(ResyncScope.ASSESSMENT_HISTORY, ResyncScope.fromName("ASSESSMENT_HISTORY"))
    }

    @Test
    fun fromName_missingOrUnknownIsNull() {
        assertNull(ResyncScope.fromName(null))
        assertNull(ResyncScope.fromName(""))
        assertNull(ResyncScope.fromName("FOLLOW_UPS"))
        assertNull(ResyncScope.fromName("members"))
    }

    @Test
    fun minOf_keepsTheWiderScope() {
        assertEquals(ResyncScope.HOUSEHOLDS, minOf(ResyncScope.ASSESSMENT_HISTORY, ResyncScope.HOUSEHOLDS))
        assertEquals(ResyncScope.MEMBERS, minOf(ResyncScope.MEMBERS, ResyncScope.ASSESSMENT_HISTORY))
        assertEquals(ResyncScope.HOUSEHOLDS, minOf(ResyncScope.HOUSEHOLDS, ResyncScope.MEMBERS))
    }

    @Test
    fun removedWatermarks_coverTheScopeAndItsFallback() {
        assertEquals(
            listOf(EnvironmentKey.HOUSEHOLDS_LAST_SYNCED, EnvironmentKey.MEMBERS_LAST_SYNCED, EnvironmentKey.SERVER_LAST_SYNCED),
            ResyncScope.HOUSEHOLDS.removedWatermarks,
        )
        assertEquals(
            listOf(EnvironmentKey.MEMBERS_LAST_SYNCED, EnvironmentKey.SERVER_LAST_SYNCED),
            ResyncScope.MEMBERS.removedWatermarks,
        )
        assertTrue(ResyncScope.ASSESSMENT_HISTORY.removedWatermarks.isEmpty())
    }

    @Test
    fun removedWatermarks_neverIncludeFollowUps() {
        ResyncScope.entries.forEach {
            assertTrue(EnvironmentKey.FOLLOW_UPS_LAST_SYNCED !in it.removedWatermarks)
        }
    }
}
