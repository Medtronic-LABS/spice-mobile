package org.medtroniclabs.uhis.data.offlinesync.model

import androidx.room.ColumnInfo
import androidx.room.Ignore
import org.medtroniclabs.uhis.appextensions.convertToUtcDateTime
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.COLUMN_TXN_ID
import org.medtroniclabs.uhis.db.entity.HH_COLUMN_MONTHLY_INCOME_RANGE
import org.medtroniclabs.uhis.db.entity.HouseholdEntity

data class HouseHold(
    @ColumnInfo(name = "id")
    var referenceId: String?,
    @ColumnInfo(name = "fhir_id")
    var id: String? = null,
    @ColumnInfo(name = "name")
    val name: String? = null,
    @ColumnInfo(name = "villageName")
    val village: String? = null,
    @ColumnInfo(name = "village_id")
    val villageId: Long? = null,
    @ColumnInfo(name = "no_of_people")
    val noOfPeople: Int? = null,
    @ColumnInfo(name = "household_no")
    val householdNo: String? = null,
    @ColumnInfo(name = "shasthya_shebika_id")
    val shasthyaShebikaId: Long? = null,
    @ColumnInfo(name = "sub_village_id")
    val subVillageId: Long? = null,
    @ColumnInfo(name = "household_type")
    val householdType: String? = null,
    @ColumnInfo(name = "monthly_income")
    val monthlyIncome: Double? = null,
    @ColumnInfo(name = HH_COLUMN_MONTHLY_INCOME_RANGE)
    var monthlyIncomeRange: String? = null,
    @ColumnInfo(name = "latitude")
    val latitude: Double = 0.0,
    @ColumnInfo(name = "longitude")
    val longitude: Double = 0.0,
    @ColumnInfo(name = "created_at")
    val createdAt: Long? = null,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long? = null,
    val version: String? = null,
    val formVersion: Long? = null,
    val lastUpdated: String? = null,
    @ColumnInfo("disability_persons_count")
    var disabilityPersonsCount: Int? = null,
    @ColumnInfo("household_head_occupation")
    val householdHeadOccupation: String? = null,
    @ColumnInfo("other_occupation")
    val otherOccupation: String? = null,
    /**
     * Spice user who registered the household. BE field createdBySpiceUserId; stored locally as
     * [org.medtroniclabs.uhis.db.entity.BaseEntity.createdBy].
     */
    @ColumnInfo("created_by")
    val createdBySpiceUserId: Long? = null,
    @ColumnInfo(name = COLUMN_TXN_ID)
    var txnId: String? = null,
) {
    @Ignore
    var provenance: ProvenanceDto = ProvenanceDto(
        modifiedDate = (updatedAt ?: 0L).convertToUtcDateTime(),
    )

    @Ignore
    var householdMembers: MutableList<HouseHoldMember> = mutableListOf()

    fun toHouseholdEntity(
        status: OfflineSyncStatus = OfflineSyncStatus.Success,
        id: Long = 0,
    ): HouseholdEntity =
        HouseholdEntity(
            id = id,
            householdNo = this.householdNo,
            name = this.name.orEmpty(),
            villageId = this.villageId ?: 0L,
            noOfPeople = this.noOfPeople ?: 0,
            shasthyaShebikaId = this.shasthyaShebikaId,
            subVillageId = this.subVillageId,
            householdType = this.householdType,
            monthlyIncome = this.monthlyIncome,
            monthlyIncomeRange = this.monthlyIncomeRange,
            latitude = this.latitude,
            longitude = this.longitude,
            version = this.version,
            formVersion = this.formVersion,
            lastUpdated = this.lastUpdated,
            disabilityPersonsCount = this.disabilityPersonsCount,
            householdHeadOccupation = this.householdHeadOccupation,
            otherOccupation = this.otherOccupation,
            txnId = this.txnId,
        ).apply {
            val sourceCreatedAt = this@HouseHold.createdAt
            val sourceUpdatedAt = this@HouseHold.updatedAt
            val newCreateAt = if (sourceCreatedAt == null || sourceCreatedAt == 0L) {
                System.currentTimeMillis()
            } else {
                sourceCreatedAt
            }
            val newUpdatedAt = if (sourceUpdatedAt == null || sourceUpdatedAt < newCreateAt) {
                newCreateAt
            } else {
                sourceUpdatedAt
            }
            fhirId = this@HouseHold.id.toString()
            sync_status = status
            createdAt = newCreateAt
            updatedAt = newUpdatedAt
            // Use BE creator when > 0; else 0 = "no creator" (created_by is NOT NULL, so null can't be stored).
            val creatorId = this@HouseHold.createdBySpiceUserId
            createdBy = if (creatorId != null && creatorId > 0L) creatorId else 0L
        }
}
