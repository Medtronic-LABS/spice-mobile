package org.medtroniclabs.uhis.repo

import org.junit.Assert.assertEquals
import org.junit.Test
import org.medtroniclabs.uhis.data.ClinicalWorkflow
import org.medtroniclabs.uhis.ui.MenuConstants

class WorkflowMenuPolicyTest {
    @Test
    fun `role workflow matrix remains unchanged`() {
        val workflows =
            listOf(
                MenuConstants.NCD_MENU_ID,
                MenuConstants.EYE_CARE_MENU_ID,
                MenuConstants.CATARACT_MENU_ID,
                MenuConstants.FP_MENU_ID,
                MenuConstants.PREGNANT_WOMEN_PROFILE,
                MenuConstants.PREGNANCY_OUTCOME,
                MenuConstants.RMNCH_MENU_ID,
                MenuConstants.OTHER_SERVICES,
            ).mapIndexed { index, menuId -> workflow(index.toLong(), menuId) }

        assertVisibleWorkflows(
            workflows = workflows,
            role = Role(name = "SK", isSk = true),
            expected =
                setOf(
                    MenuConstants.NCD_MENU_ID,
                    MenuConstants.EYE_CARE_MENU_ID,
                    MenuConstants.FP_MENU_ID,
                    MenuConstants.PREGNANT_WOMEN_PROFILE,
                    MenuConstants.PREGNANCY_OUTCOME,
                    MenuConstants.RMNCH_MENU_ID,
                    MenuConstants.OTHER_SERVICES,
                ),
        )
        val foPoWorkflows =
            setOf(
                MenuConstants.NCD_MENU_ID,
                MenuConstants.EYE_CARE_MENU_ID,
                MenuConstants.CATARACT_MENU_ID,
            )
        assertVisibleWorkflows(workflows, Role(name = "PO", isFoOrPo = true), foPoWorkflows)
        assertVisibleWorkflows(workflows, Role(name = "FO", isFoOrPo = true), foPoWorkflows)
        assertVisibleWorkflows(
            workflows = workflows,
            role = Role(name = "CHCP", isChcp = true),
            expected = setOf(MenuConstants.NCD_MENU_ID),
        )
    }

    private fun assertVisibleWorkflows(
        workflows: List<ClinicalWorkflow>,
        role: Role,
        expected: Set<String>,
    ) {
        val actual =
            workflows
                .filter {
                    WorkflowMenuPolicy.shouldSave(
                        clinicalWorkflow = it,
                        isSk = role.isSk,
                        isFoOrPo = role.isFoOrPo,
                        isChcp = role.isChcp,
                    )
                }.map { it.workflowName }
                .toSet()

        assertEquals(role.name, expected, actual)
    }

    private fun workflow(
        id: Long,
        menuId: String,
    ): ClinicalWorkflow =
        ClinicalWorkflow(
            id = id,
            name = menuId,
            moduleType = "ASSESSMENT",
            workflowName = menuId,
            countryId = 1,
            displayOrder = id.toInt(),
        )

    private data class Role(
        val name: String,
        val isSk: Boolean = false,
        val isFoOrPo: Boolean = false,
        val isChcp: Boolean = false,
    )
}
