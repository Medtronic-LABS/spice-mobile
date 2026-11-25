package org.medtroniclabs.uhis.db.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChiefDomEntityTest {
    private fun chiefdom(
        id: Long,
        isDefault: Boolean? = false,
    ) = ChiefDomEntity(id = id, name = "Upazila $id", districtId = 1).apply { this.isDefault = isDefault }

    @Test
    fun `picks the chiefdom flagged isDefault`() {
        val chiefdoms = listOf(chiefdom(1), chiefdom(2, isDefault = true), chiefdom(3))

        assertEquals(2L, resolveDefaultChiefdom(chiefdoms)?.id)
    }

    @Test
    fun `falls back to the first chiefdom when none is flagged`() {
        val chiefdoms = listOf(chiefdom(5, isDefault = null), chiefdom(6))

        assertEquals(5L, resolveDefaultChiefdom(chiefdoms)?.id)
    }

    @Test
    fun `returns null for an empty list`() {
        assertNull(resolveDefaultChiefdom(emptyList()))
    }
}
