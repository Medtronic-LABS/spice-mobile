package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = EntitiesName.CLINICAL_WORKFLOW_ENTITY)
data class ClinicalWorkflowEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
    val moduleType: String? = null,
    val workflowName: String? = null,
    val countryId: Long,
    val displayOrder: Int? = null,
    // Workflow manifest as sent by the server (JSON text); null when the server has none for this workflow.
    val manifest: String? = null,
    val manifestVersion: Int? = null,
)

data class NCDAssessmentClinicalWorkflow(
    val id: Long,
    val name: String,
    val workflowName: String,
    val category: String? = null,
    val groupName: String? = null,
    val cultureGroupName: String? = null,
    val subModule: String? = null,
    val displayOrder: Int? = null,
)
