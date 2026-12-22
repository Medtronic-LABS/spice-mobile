package org.medtroniclabs.uhis.ui.services

import org.medtroniclabs.uhis.model.services.ServiceStaticFilter
import org.medtroniclabs.uhis.workflow.WorkflowCapabilities
import org.medtroniclabs.uhis.workflow.WorkflowRole

/**
 * Which member-type filters the list screens offer.
 *
 * With manifests (E4-7): All Members and, off the FO/PO services screen, External Members are always offered. Every
 * other filter shows when an enabled workflow's manifest lists it and the user's role is allowed on the list
 * filter surface, so unticking a workflow removes its filters. A filter listed by several workflows (Pregnant
 * Women) shows while any of them is enabled.
 *
 * With manifests and no workflow enabled, only those always-offered filters remain. Without manifests (an older
 * server), the built-in rules, which depend on the role only.
 */
internal object ServiceFilterGating {
    /**
     * Filters for the services list (Shasthya Kormi, and FO/PO on the services screen).
     *
     * An external-member screen is scoped to external members only and offers none. Otherwise everyone gets
     * All Members. Non FO/PO users also get the external and pregnancy cohort filters. SK and FO/PO get the
     * screening service filters, only FO/PO get Cataract Screening, and only SK gets Other Services.
     */
    fun forServices(
        isExternalMember: Boolean,
        isFoPo: Boolean,
        isSk: Boolean,
        capabilities: List<WorkflowCapabilities> = emptyList(),
        manifestsEnabled: Boolean = capabilities.isNotEmpty(),
    ): List<ServiceStaticFilter> =
        if (!manifestsEnabled) {
            builtInServices(isExternalMember, isFoPo, isSk)
        } else {
            buildList {
                if (isExternalMember) return@buildList
                add(ServiceStaticFilter.ALL_MEMBERS)
                if (!isFoPo) add(ServiceStaticFilter.EXTERNAL_MEMBERS)
                val role = WorkflowRole.of(isSk && !isFoPo, isFoPo, isChcp = false)
                addAll(SERVICES_WORKFLOW_FILTERS.filter { offered(it, role, capabilities) })
            }
        }

    private fun builtInServices(
        isExternalMember: Boolean,
        isFoPo: Boolean,
        isSk: Boolean,
    ): List<ServiceStaticFilter> =
        buildList {
            if (isExternalMember) return@buildList
            add(ServiceStaticFilter.ALL_MEMBERS)
            if (!isFoPo) {
                add(ServiceStaticFilter.EXTERNAL_MEMBERS)
                add(ServiceStaticFilter.CHILDREN_UNDER_TWO_YEARS)
                add(ServiceStaticFilter.PREGNANT_WOMEN)
                add(ServiceStaticFilter.EXTERNAL_PREGNANT_WOMEN)
                add(ServiceStaticFilter.HIGH_RISK_PREGNANT_WOMEN)
                add(ServiceStaticFilter.FAMILY_PLANNING_COUNSELLING_ELIGIBLE)
                add(ServiceStaticFilter.POSTNATAL_CARE_MOTHERS)
                add(ServiceStaticFilter.EXPECTED_DELIVERIES)
                add(ServiceStaticFilter.PENDING_DELIVERIES)
            }
            if (isFoPo || isSk) {
                add(ServiceStaticFilter.NCD_SERVICES)
                if (isFoPo) {
                    add(ServiceStaticFilter.CATARACT_SCREENING)
                }
                add(ServiceStaticFilter.EYE_SCREENING)
                if (isSk) {
                    add(ServiceStaticFilter.OTHER_SERVICES)
                }
            }
        }

    /** Filters for the FO/PO member search: member-type options only. */
    fun forMemberSearch(
        capabilities: List<WorkflowCapabilities> = emptyList(),
        manifestsEnabled: Boolean = capabilities.isNotEmpty(),
    ): List<ServiceStaticFilter> =
        if (!manifestsEnabled) {
            builtInMemberSearch()
        } else {
            listOf(ServiceStaticFilter.ALL_MEMBERS) +
                MEMBER_SEARCH_WORKFLOW_FILTERS.filter { offered(it, WorkflowRole.FO_PO, capabilities) }
        }

    private fun offered(
        filter: ServiceStaticFilter,
        role: WorkflowRole,
        capabilities: List<WorkflowCapabilities>,
    ): Boolean = capabilities.any { filter.name in it.listFilters && role in it.listFilterRoles }

    // The order the dropdown has always had.
    private val SERVICES_WORKFLOW_FILTERS =
        listOf(
            ServiceStaticFilter.CHILDREN_UNDER_TWO_YEARS,
            ServiceStaticFilter.PREGNANT_WOMEN,
            ServiceStaticFilter.EXTERNAL_PREGNANT_WOMEN,
            ServiceStaticFilter.HIGH_RISK_PREGNANT_WOMEN,
            ServiceStaticFilter.FAMILY_PLANNING_COUNSELLING_ELIGIBLE,
            ServiceStaticFilter.POSTNATAL_CARE_MOTHERS,
            ServiceStaticFilter.EXPECTED_DELIVERIES,
            ServiceStaticFilter.PENDING_DELIVERIES,
            ServiceStaticFilter.NCD_SERVICES,
            ServiceStaticFilter.CATARACT_SCREENING,
            ServiceStaticFilter.EYE_SCREENING,
            ServiceStaticFilter.OTHER_SERVICES,
        )

    private val MEMBER_SEARCH_WORKFLOW_FILTERS =
        listOf(
            ServiceStaticFilter.NCD_SERVICES,
            ServiceStaticFilter.CATARACT_SCREENING,
            ServiceStaticFilter.EYE_SCREENING,
        )

    private fun builtInMemberSearch(): List<ServiceStaticFilter> =
        listOf(
            ServiceStaticFilter.ALL_MEMBERS,
            ServiceStaticFilter.NCD_SERVICES,
            ServiceStaticFilter.CATARACT_SCREENING,
            ServiceStaticFilter.EYE_SCREENING,
        )
}
