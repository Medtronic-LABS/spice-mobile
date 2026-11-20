package org.medtroniclabs.uhis.ui.patient.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity

class SearchingInUpazilaTest {
    private val own = 10L

    private fun upazila(
        id: Long,
        name: String,
        districtId: Long = 1,
    ) = ChiefDomEntity(id = id, name = name, districtId = districtId)

    @Test
    fun `orders own upazila first then the rest of its district by name`() {
        val upazilas = listOf(
            upazila(12, "Ulipur"),
            upazila(own, "Kaliganj"),
            upazila(11, "Chilmari"),
            upazila(20, "Other district", districtId = 2),
            upazila(11, "Chilmari"),
        )

        val ordered = orderDistrictUpazilas(upazilas, own)

        assertEquals(listOf(own, 11L, 12L), ordered.map { it.id })
    }

    @Test
    fun `returns no upazilas when the own upazila is unknown`() {
        assertTrue(orderDistrictUpazilas(listOf(upazila(11, "Chilmari")), own).isEmpty())
    }

    private fun union(chiefdomId: Long?) = VillageEntity(id = 22, name = "Union", countryId = 1, chiefdomId = chiefdomId)

    @Test
    fun `patient from own upazila keeps edit`() {
        assertFalse(isFromOtherUpazila(22, union(own), own))
    }

    @Test
    fun `patient from another upazila hides edit`() {
        assertTrue(isFromOtherUpazila(22, union(12), own))
    }

    @Test
    fun `union missing from the local table counts as another upazila`() {
        assertTrue(isFromOtherUpazila(22, null, own))
    }

    @Test
    fun `patient with no union keeps edit`() {
        assertFalse(isFromOtherUpazila(null, null, own))
    }
}
