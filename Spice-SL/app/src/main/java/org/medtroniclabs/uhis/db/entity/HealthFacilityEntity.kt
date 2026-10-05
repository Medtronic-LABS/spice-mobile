package org.medtroniclabs.uhis.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = EntitiesName.HEALTH_FACILITY_ENTITY)
data class HealthFacilityEntity(
    @PrimaryKey
    val id: Long,
    val name: String,
    val tenantId: Long,
    val districtId: Long,
    val chiefdomId: Long,
    val fhirId: String? = null,
    val type: String? = null,
    val isDefault: Boolean = false,
    val isUserSite: Boolean = false,
    val phoneNumber: String? = null,
    /** Village ids from user-data `linkedVillages`; used to scope Patient Type site list. */
    val linkedVillageIds: ArrayList<Long>? = null,
)
