package org.medtroniclabs.uhis.ui.patient

import org.junit.Assert.assertEquals
import org.junit.Test
import org.medtroniclabs.uhis.data.model.FilterModel
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity

class PatientsDataSourceFilterTest {
    private val districts = listOf(
        DistrictEntity(id = 1, name = "Lalmonirhat", divisionId = 1, countryId = 1),
        DistrictEntity(id = 2, name = "Gazipur", divisionId = 2, countryId = 1),
        DistrictEntity(id = 3, name = "Manikganj", divisionId = 2, countryId = 1),
        DistrictEntity(id = 5, name = "Jessore", divisionId = 3, countryId = 1),
    )

    private val upazilas = listOf(
        ChiefDomEntity(id = 1, name = "Lalmonirhat Sadar", districtId = 1),
        ChiefDomEntity(id = 2, name = "Hatibandha", districtId = 1),
        ChiefDomEntity(id = 6, name = "Gazipur City Corporation", districtId = 2),
        ChiefDomEntity(id = 7, name = "Gazipur Sadar", districtId = 2),
        ChiefDomEntity(id = 12, name = "Daulatpur", districtId = 3),
        ChiefDomEntity(id = 25, name = "Abhaynagar", districtId = 5),
    )

    private fun filter(
        divisionId: Long? = null,
        districtId: Long? = null,
        upazilaIds: List<Long>? = null,
    ) = FilterModel(
        divisionId = divisionId,
        districtId = districtId,
        upazilaIds = upazilaIds,
    )

    private fun resolve(filter: FilterModel) =
        resolveUpazilaIds(
            filter = filter,
            allUpazila = upazilas,
            allDistricts = districts,
        )

    @Test
    fun `division selection resolves only upazilas in that division`() {
        assertEquals(listOf(6L, 7L, 12L), resolve(filter(divisionId = 2)))
    }

    @Test
    fun `district selection resolves only upazilas in that district`() {
        assertEquals(listOf(1L, 2L), resolve(filter(divisionId = 1, districtId = 1)))
    }

    @Test
    fun `explicit upazila selection takes precedence`() {
        assertEquals(listOf(7L), resolve(filter(divisionId = 2, districtId = 2, upazilaIds = listOf(7))))
    }

    @Test
    fun `no geographic selection resolves all assigned upazilas`() {
        assertEquals(upazilas.map { it.id }, resolve(filter()))
    }
}
