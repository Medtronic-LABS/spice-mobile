package org.medtroniclabs.uhis.data.offlinesync.model

import androidx.room.ColumnInfo
import androidx.room.Ignore
import org.medtroniclabs.uhis.appextensions.convertToUtcDateTime
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.COLUMN_TXN_ID
import org.medtroniclabs.uhis.db.entity.HouseholdMemberEntity

data class HouseHoldMember(
    @ColumnInfo("id")
    val referenceId: String?,
    @ColumnInfo(name = "fhir_id")
    var id: String? = null,
    @ColumnInfo("name")
    val name: String? = null,
    @ColumnInfo("household_id")
    var householdReferenceId: String? = null,
    @ColumnInfo("household_fhir_id")
    var householdId: String? = null,
    @ColumnInfo("date_of_birth")
    val dateOfBirth: String? = null,
    @ColumnInfo("phone_number")
    val phoneNumber: String?,
    @ColumnInfo("phone_number_category")
    var phoneNumberCategory: String? = "",
    @ColumnInfo("patient_id")
    val patientId: String? = null,
    @ColumnInfo("gender")
    val gender: String? = null,
    @ColumnInfo("created_at")
    val createdAt: Long? = null,
    @ColumnInfo("updated_at")
    val updatedAt: Long? = null,
    @ColumnInfo(name = "village_name")
    val village: String? = null,
    @ColumnInfo(name = "village_id")
    val villageId: Long? = null,
    @ColumnInfo(name = "sub_village_name")
    val subVillage: String? = null,
    @ColumnInfo("shasthya_kormi_id")
    var shasthyaKormiId: Long? = null,
    @ColumnInfo("chiefdom_id")
    var chiefdomId: Long? = null,
    @ColumnInfo(name = "sub_village_id")
    val subVillageId: Long? = null,
    @ColumnInfo(name = "shasthya_shebika_id")
    val shasthyaShebikaId: Long? = null,
    val motherReferenceId: String? = null,
    val isActive: Boolean = true,
    val version: String? = null,
    val formVersion: Long? = null,
    val lastUpdated: String? = null,
    var deceasedReason: String? = null,
    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
    @ColumnInfo("id_type")
    val idType: String? = null,
    @ColumnInfo("national_id")
    val nationalId: String? = null,
    @ColumnInfo("is_house_hold_head")
    val isHouseholdHead: Boolean = false,
    @ColumnInfo("assignHousehold")
    val assignHousehold: Int? = null,
    @ColumnInfo("guardian_hh_member_id")
    val guardianId: Long? = null,
    @ColumnInfo("guardian_hh_member_fhir_id")
    val guardianFhirId: String? = null,
    @ColumnInfo("marital_status")
    val maritalStatus: String? = null,
    @ColumnInfo("disability")
    val disability: String? = null,
    @ColumnInfo("qr_code")
    var qrCode: String? = null,
    val createdByRoleName: String? = null,
    /**
     * Spice user who registered the member. BE field [createdBySpiceUserId]; stored locally as
     * [org.medtroniclabs.uhis.db.entity.BaseEntity.createdBy].
     */
    @ColumnInfo("created_by")
    val createdBySpiceUserId: Long? = null,
    @ColumnInfo(name = COLUMN_TXN_ID)
    var txnId: String? = null,
) {
    @Ignore
    var isChild: Boolean? = false

    @Ignore
    var provenance: ProvenanceDto = ProvenanceDto(
        modifiedDate = (updatedAt ?: 0L).convertToUtcDateTime(),
    )

    @Ignore
    var assessments = listOf<Assessment>()

    @Ignore
    var children: List<HouseHoldMember>? = null

    fun toHouseholdMemberEntity(
        hhId: Long?,
        status: OfflineSyncStatus,
        id: Long = 0,
    ): HouseholdMemberEntity =
        HouseholdMemberEntity(
            id = id,
            name = this.name.orEmpty(),
            phoneNumber = this.phoneNumber,
            phoneNumberCategory = this.phoneNumberCategory,
            dateOfBirth = this.dateOfBirth.orEmpty(),
            gender = this.gender.orEmpty(),
            householdId = hhId,
            patientId = this.patientId,
            villageId = this.villageId,
            shasthyaShebikaId = this.shasthyaShebikaId,
            shasthyaKormiId = this.shasthyaKormiId,
            chiefdomId = this.chiefdomId,
            subVillageId = this.subVillageId,
            isActive = this.isActive,
            version = this.version,
            formVersion = this.formVersion,
            lastUpdated = this.lastUpdated,
            motherReferenceId = this.motherReferenceId?.toLongOrNull(),
            deceasedReason = this.deceasedReason,
            latitude = this.latitude,
            longitude = this.longitude,
            idType = this.idType ?: "",
            nationalId = this.nationalId,
            isHouseholdHead = this.isHouseholdHead,
            householdFhirId = this.householdId,
            guardianId = this.guardianId,
            guardianFhirId = this.guardianFhirId,
            maritalStatus = this.maritalStatus,
            disability = this.disability,
            qrCode = this.qrCode,
            createdByRoleName = this.createdByRoleName,
            txnId = this.txnId,
        ).apply {
            val sourceCreatedAt = this@HouseHoldMember.createdAt
            val sourceUpdatedAt = this@HouseHoldMember.updatedAt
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
            fhirId = this@HouseHoldMember.id.toString()
            sync_status = status
            createdAt = newCreateAt
            updatedAt = newUpdatedAt
            // Use BE creator when > 0; else 0 = "no creator" (created_by is NOT NULL, so null can't be stored).
            val creatorId = this@HouseHoldMember.createdBySpiceUserId
            createdBy = if (creatorId != null && creatorId > 0L) creatorId else 0L
        }
}
