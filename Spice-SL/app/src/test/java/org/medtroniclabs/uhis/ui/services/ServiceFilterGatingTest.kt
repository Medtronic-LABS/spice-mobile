package org.medtroniclabs.uhis.ui.services

import org.junit.Assert.assertEquals
import org.junit.Test
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.ALL_MEMBERS
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.CATARACT_SCREENING
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.CHILDREN_UNDER_TWO_YEARS
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.EXPECTED_DELIVERIES
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.EXTERNAL_MEMBERS
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.EXTERNAL_PREGNANT_WOMEN
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.EYE_SCREENING
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.FAMILY_PLANNING_COUNSELLING_ELIGIBLE
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.HIGH_RISK_PREGNANT_WOMEN
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.NCD_SERVICES
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.OTHER_SERVICES
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.PENDING_DELIVERIES
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.POSTNATAL_CARE_MOTHERS
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter.PREGNANT_WOMEN

/**
 * Pins today's list filters per role (extracted from `ServicesViewModel` and `MemberSearchViewModel`
 * with no behaviour change). Order matters: it is the dropdown order.
 */
class ServiceFilterGatingTest {
    private val rmnchCohorts = listOf(
        EXTERNAL_MEMBERS,
        CHILDREN_UNDER_TWO_YEARS,
        PREGNANT_WOMEN,
        EXTERNAL_PREGNANT_WOMEN,
        HIGH_RISK_PREGNANT_WOMEN,
        FAMILY_PLANNING_COUNSELLING_ELIGIBLE,
        POSTNATAL_CARE_MOTHERS,
        EXPECTED_DELIVERIES,
        PENDING_DELIVERIES,
    )

    @Test
    fun externalMemberScreen_offersNoFilters() {
        assertEquals(emptyList<Any>(), ServiceFilterGating.forServices(isExternalMember = true, isFoPo = false, isSk = true))
        assertEquals(emptyList<Any>(), ServiceFilterGating.forServices(isExternalMember = true, isFoPo = true, isSk = false))
    }

    @Test
    fun sk_getsCohortFiltersAndScreeningFilters_withoutCataract() {
        assertEquals(
            listOf(ALL_MEMBERS) + rmnchCohorts + listOf(NCD_SERVICES, EYE_SCREENING, OTHER_SERVICES),
            ServiceFilterGating.forServices(isExternalMember = false, isFoPo = false, isSk = true),
        )
    }

    @Test
    fun foPo_getsScreeningFiltersIncludingCataract_withoutCohorts() {
        assertEquals(
            listOf(ALL_MEMBERS, NCD_SERVICES, CATARACT_SCREENING, EYE_SCREENING),
            ServiceFilterGating.forServices(isExternalMember = false, isFoPo = true, isSk = false),
        )
    }

    @Test
    fun otherRoles_getCohortFiltersOnly() {
        assertEquals(
            listOf(ALL_MEMBERS) + rmnchCohorts,
            ServiceFilterGating.forServices(isExternalMember = false, isFoPo = false, isSk = false),
        )
    }

    @Test
    fun foPoMemberSearch_offersMemberTypeOptions() {
        assertEquals(
            listOf(ALL_MEMBERS, NCD_SERVICES, CATARACT_SCREENING, EYE_SCREENING),
            ServiceFilterGating.forMemberSearch(),
        )
    }

    @Test
    fun manifestsOnButEveryWorkflowOff_offersOnlyTheAlwaysOnFilters() {
        assertEquals(
            listOf(ALL_MEMBERS, EXTERNAL_MEMBERS),
            ServiceFilterGating.forServices(isExternalMember = false, isFoPo = false, isSk = true, manifestsEnabled = true),
        )
        assertEquals(
            listOf(ALL_MEMBERS),
            ServiceFilterGating.forServices(isExternalMember = false, isFoPo = true, isSk = false, manifestsEnabled = true),
        )
        assertEquals(
            listOf(ALL_MEMBERS, EXTERNAL_MEMBERS),
            ServiceFilterGating.forServices(isExternalMember = false, isFoPo = false, isSk = false, manifestsEnabled = true),
        )
        assertEquals(
            emptyList<Any>(),
            ServiceFilterGating.forServices(isExternalMember = true, isFoPo = false, isSk = true, manifestsEnabled = true),
        )
        assertEquals(listOf(ALL_MEMBERS), ServiceFilterGating.forMemberSearch(manifestsEnabled = true))
    }

    @Test
    fun noManifestsFromServer_stillOffersTheBuiltInFilters() {
        assertEquals(
            listOf(ALL_MEMBERS) + rmnchCohorts + listOf(NCD_SERVICES, EYE_SCREENING, OTHER_SERVICES),
            ServiceFilterGating.forServices(isExternalMember = false, isFoPo = false, isSk = true, manifestsEnabled = false),
        )
    }
}
