package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = EntitiesName.CLINICAL_WORKFLOW_CONDITION_ENTITY)
data class ClinicalWorkflowConditionEntity(
    @PrimaryKey(autoGenerate = true)
    var id: Long = 0,
    val gender: String? = null,
    val maxAge: Int? = null,
    val minAge: Int? = null,
    val clinicalWorkflowId: Long,
    val subModule: String? = null,
    val moduleType: String,
    val groupName: String? = null,
    val cultureGroupName: String? = null,
    val category: String? = null,
)
