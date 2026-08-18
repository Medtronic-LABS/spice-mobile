package org.medtroniclabs.uhis.common

import org.medtroniclabs.uhis.common.RoleConstant.COMMUNITY_HEALTH_CARE_PROVIDER
import org.medtroniclabs.uhis.common.RoleConstant.HEALTH_EDUCATOR
import kotlin.collections.get

object RoleConstant {
    const val SHASTIYA_KORMI = "SHASTIYA_KORMI"
    const val COMMUNITY_HEALTH_WORKER = "CHW"
    const val PO = "PO"
    const val FO = "FO"
    val CHWs = arrayOf(SHASTIYA_KORMI, COMMUNITY_HEALTH_WORKER, PO, FO)
    const val NURSE = "NURSE"

    const val COMMUNITY_HEALTH_CARE_PROVIDER = "COMMUNITY_HEALTH_CARE_PROVIDER"

    /**
     * [COMMUNITY_HEALTH_CARE_PROVIDER]
     */
    const val CHCP = "CHCP"
    const val PROGRAM_ORGANIZER = "PROGRAM_ORGANIZER"
    const val FIELD_ORGANIZER = "FIELD_ORGANIZER"
    const val HEALTH_EDUCATOR = "HEALTH_EDUCATOR"
    const val TECHNICAL_TELECOUNSELOR = "TECHNICAL_TELECOUNSELOR"
    const val NON_TECHNICAL_TELECOUNSELOR = "NON_TECHNICAL_TELECOUNSELOR"

    /**
     * [HEALTH_EDUCATOR]
     */
    const val HE = "HE"
    const val PARAMEDIC = "NON_TECH_TELECOUNSELOR"
    const val MEDICAL_DOCTOR = "TECH_TELECOUNSELOR"

    private val DisplayNames = mapOf(
        NURSE to "Nurse",
        COMMUNITY_HEALTH_CARE_PROVIDER to "CHCP",
        CHCP to "CHCP",
        PROGRAM_ORGANIZER to "Program Organizer",
        MEDICAL_DOCTOR to "TC Tech",
        HEALTH_EDUCATOR to "Health Educator",
        TECHNICAL_TELECOUNSELOR to "Technical Telecounselor",
        NON_TECHNICAL_TELECOUNSELOR to "Non Technical Telecounselor",
        HE to "Health Educator",
        PARAMEDIC to "TC Non Tech",
        FIELD_ORGANIZER to "FO",
        SHASTIYA_KORMI to "Shashtiya Kormi",
        PO to "Program Organizer",
        FO to "Field Organizer",
        COMMUNITY_HEALTH_WORKER to "Community Health Worker",
    )

    fun getRoleInDisplayFormatWithBraces(role: String?): String {
        val value = DisplayNames[role] ?: return ""
        return "($value)"
    }
}
