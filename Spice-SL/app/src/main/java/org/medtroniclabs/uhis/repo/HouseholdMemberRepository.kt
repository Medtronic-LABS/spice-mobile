package org.medtroniclabs.uhis.repo

import android.location.Location
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.CommonUtils.getStringOrEmptyString
import org.medtroniclabs.uhis.common.RoleConstant
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.ChildVisitDetail
import org.medtroniclabs.uhis.db.entity.HouseholdMemberEntity
import org.medtroniclabs.uhis.db.entity.MemberClinicalEntity
import org.medtroniclabs.uhis.db.entity.PregnancyDetail
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration
import org.medtroniclabs.uhis.mappingkey.MemberRegistration
import org.medtroniclabs.uhis.mappingkey.MemberRegistration.ID_MARITAL_STATUS
import org.medtroniclabs.uhis.model.assessment.AssessmentMemberDetails
import org.medtroniclabs.uhis.model.services.ServiceStaticFilter
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.deceasedReason
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.isDeceased
import java.util.UUID
import javax.inject.Inject

class HouseholdMemberRepository @Inject constructor(
    private var roomHelper: RoomHelper,
) {
    suspend fun registerMember(
        map: HashMap<String, Any>,
        householdId: Long?,
        entity: HouseholdMemberEntity? = null,
        parentReferenceId: Long? = null,
        location: Location?,
        formVersion: Long? = null,
    ): Long {
        // Intentionally the raw stamped SS (not getMemberDetailsByIdWithActiveSs), since the form was
        // loaded with the sub-village's current active SS. Diffing against the raw value here means a
        // reassigned SS alone is detected as a meaningful change, so saving still persists the current
        // SS even if the user changes nothing else on the form.
        val beforeMember = if (entity != null) roomHelper.getMemberDetailsByID(entity.id) else null

        val memberEntity = createOrUpdateHouseHoldMemberEntity(map, householdId, entity, parentReferenceId, location)

        // If updating a member and isHouseholdHead is not explicitly set in the map, preserve the old value
        if (entity != null && beforeMember != null && !map.containsKey(MemberRegistration.IS_HOUSEHOLD_HEAD)) {
            memberEntity.isHouseholdHead = beforeMember.isHouseholdHead
        }

        if (entity != null && beforeMember != null && !hasMeaningfulMemberChanges(beforeMember, memberEntity)) {
            return entity.id
        }

        memberEntity.formVersion = formVersion
        val memberId = roomHelper.registerMember(memberEntity)

        // Only perform household-related operations if householdId is not null
        if (householdId != null) {
            // Keep members using the Household Head's phone number in sync when it changes.
            if (
                memberEntity.isHouseholdHead &&
                (beforeMember == null || beforeMember.phoneNumber != memberEntity.phoneNumber)
            ) {
                roomHelper.updatePhoneNumberForMembersByCategory(
                    householdId,
                    memberEntity.phoneNumber,
                    MemberRegistration.PhoneNumberCategory.HOUSEHOLD_HEAD.value,
                )
            }

            // If updating a member who is household head, update household name with member's name
            if (entity != null && memberEntity.isHouseholdHead && memberEntity.name.isNotEmpty()) {
                val householdEntity = roomHelper.getHouseHoldDetailsByIdWithActiveSs(householdId)
                householdEntity.name = memberEntity.name
                householdEntity.updatedAt = System.currentTimeMillis()
                householdEntity.sync_status = OfflineSyncStatus.NotSynced
                // Fresh txnId so this household rename retry can be deduped independently of the member edit.
                householdEntity.txnId = UUID.randomUUID().toString()
                roomHelper.updateHousehold(householdEntity)
            }

            // Update Member count in household only in insert case
            if (entity == null) {
                roomHelper.updateHeadCountIfUnderCounted(householdId)
            }

            roomHelper.updateDisabilityPersonsCountIfUnderCounted(householdId)
        }

        return memberId
    }

    /**
     * Returns true when any compared business field differs.
     */
    private fun hasMeaningfulMemberChanges(
        before: HouseholdMemberEntity,
        after: HouseholdMemberEntity,
    ): Boolean {
        if (before.name != after.name) return true
        if (before.phoneNumber != after.phoneNumber) return true
        if (before.phoneNumberCategory != after.phoneNumberCategory) return true
        if (before.dateOfBirth != after.dateOfBirth) return true
        if (before.gender != after.gender) return true
        if (before.householdId != after.householdId) return true
        if (before.villageId != after.villageId) return true
        if (before.shasthyaShebikaId != after.shasthyaShebikaId) return true
        if (before.shasthyaKormiId != after.shasthyaKormiId) return true
        if (before.subVillageId != after.subVillageId) return true
        if (before.motherReferenceId != after.motherReferenceId) return true
        if (before.idType != after.idType) return true
        if (before.nationalId != after.nationalId) return true
        if (before.isHouseholdHead != after.isHouseholdHead) return true
        if (before.guardianId != after.guardianId) return true
        if (before.maritalStatus != after.maritalStatus) return true
        if (before.disability != after.disability) return true
        if (before.qrCode != after.qrCode) return true
        return false
    }

    private suspend fun createOrUpdateHouseHoldMemberEntity(
        map: HashMap<String, Any>,
        householdId: Long?,
        entity: HouseholdMemberEntity? = null,
        parentReferenceId: Long?,
        location: Location?,
    ): HouseholdMemberEntity {
        val householdMemberEntity = entity ?: HouseholdMemberEntity()

        val name = map[MemberRegistration.NAME]
        householdMemberEntity.name = getStringOrEmptyString(name)

        parentReferenceId?.let {
            householdMemberEntity.motherReferenceId = it
        }

        val phoneNumber = map[MemberRegistration.PHONE_NUMBER]
        householdMemberEntity.phoneNumber = getStringOrEmptyString(phoneNumber)

        val phoneNumberCategory = map[MemberRegistration.PHONE_NUMBER_CATEGORY]
        householdMemberEntity.phoneNumberCategory = getStringOrEmptyString(phoneNumberCategory)

        val dateOfBirth = map[MemberRegistration.DATE_OF_BIRTH]
        householdMemberEntity.dateOfBirth = getStringOrEmptyString(dateOfBirth)

        val gender = map[MemberRegistration.GENDER]
        householdMemberEntity.gender = getStringOrEmptyString(gender)

        val idType = map[MemberRegistration.ID_TYPE]
        householdMemberEntity.idType = getStringOrEmptyString(idType)

        val nationalId = map[MemberRegistration.NATIONAL_ID]
        householdMemberEntity.nationalId = nationalId?.toString()?.takeIf { it.isNotEmpty() }

        val isHouseholdHead = map[MemberRegistration.IS_HOUSEHOLD_HEAD]
        householdMemberEntity.isHouseholdHead = isHouseholdHead == true

        val householdFhirId = map[MemberRegistration.HOUSEHOLD_FHIR_ID]
        householdMemberEntity.householdFhirId = householdFhirId?.toString()?.takeIf { it.isNotEmpty() }

        val isDeceased = map[isDeceased]
        if (isDeceased != null && isDeceased is Boolean && isDeceased) {
            householdMemberEntity.isActive = false
        }

        val deceasedReason = map[deceasedReason]
        if (deceasedReason != null && deceasedReason is String) {
            householdMemberEntity.deceasedReason = deceasedReason
        }

        householdMemberEntity.householdId = householdId

        // Ensure the member carries its household's FHIR id so it can be linked on the
        // backend when uploaded standalone (i.e. added to an already-synced household).
        if (householdMemberEntity.householdFhirId.isNullOrEmpty() && householdId != null) {
            val householdFhir = runCatching { roomHelper.getHouseHoldDetailsByIdWithActiveSs(householdId) }.getOrNull()?.fhirId
            if (!householdFhir.isNullOrEmpty()) {
                householdMemberEntity.householdFhirId = householdFhir
            }
        }

        val maritalStatus = map[ID_MARITAL_STATUS]
        if (maritalStatus != null && maritalStatus is String) {
            householdMemberEntity.maritalStatus = maritalStatus
        }

        val disability = map[MemberRegistration.ID_DISABILITY]
        if (disability != null && disability is String) {
            householdMemberEntity.disability = disability
        }

        val qrCode = map[MemberRegistration.QR_CODE]
        if (qrCode != null && qrCode is String) {
            householdMemberEntity.qrCode = qrCode
        }

        val guardianId = CommonUtils.getLongOrNull(map[MemberRegistration.ID_GUARDIAN])
        if (guardianId != null) {
            householdMemberEntity.guardianId = guardianId
            // Fetch member details for the guardian to store FhirId
            householdMemberEntity.guardianFhirId = getMemberDetailsByID(guardianId).data?.fhirId
        }

        val currentTime = System.currentTimeMillis()

        if (entity == null) {
            householdMemberEntity.createdByRoleName = SecuredPreference.getRole().takeIf { it.isNotBlank() }
            householdMemberEntity.createdBy = SecuredPreference.getUserId()
            // If householdId is null, get location fields from form map
            if (householdId == null) {
                val villageIdFromMap = CommonUtils.getLongOrNull(map[HouseHoldRegistration.VILLAGE_ID])
                if (villageIdFromMap != null) {
                    householdMemberEntity.villageId = villageIdFromMap
                }

                val shasthyaShebikaIdFromMap = CommonUtils.getLongOrNull(map[HouseHoldRegistration.SHASTHYA_SHEBIKA_ID])
                if (shasthyaShebikaIdFromMap != null) {
                    householdMemberEntity.shasthyaShebikaId = shasthyaShebikaIdFromMap
                }

                val subVillageIdFromMap = CommonUtils.getLongOrNull(map[HouseHoldRegistration.SUB_VILLAGE_ID])
                if (subVillageIdFromMap != null) {
                    householdMemberEntity.subVillageId = subVillageIdFromMap
                }
                applyLocationFromMap(householdMemberEntity, map)
            } else {
                // For regular members, derive full location hierarchy from household.
                val householdDetails =
                    try {
                        roomHelper.getHouseHoldDetailsByIdWithActiveSs(householdId)
                    } catch (_: Exception) {
                        null
                    }
                if (householdDetails != null) {
                    householdMemberEntity.villageId = householdDetails.villageId
                    householdMemberEntity.shasthyaShebikaId = householdDetails.shasthyaShebikaId
                    householdMemberEntity.subVillageId = householdDetails.subVillageId
                } else {
                    // Defensive fallback for stale/invalid household references.
                    applyLocationFromMap(householdMemberEntity, map)
                }
                householdMemberEntity.createdAt = currentTime
            }
        } else {
            householdMemberEntity.sync_status = OfflineSyncStatus.NotSynced
            if (householdId == null) {
                applyLocationFromMap(householdMemberEntity, map)
            }
        }
        householdMemberEntity.updatedAt = currentTime
        // New txnId on every create/edit so interrupted sync retries can be deduped server-side.
        householdMemberEntity.txnId = UUID.randomUUID().toString()
        location?.let {
            householdMemberEntity.latitude = it.latitude
            householdMemberEntity.longitude = it.longitude
        }

        applyShasthyaKormiId(householdMemberEntity)

        return householdMemberEntity
    }

    private suspend fun applyShasthyaKormiId(member: HouseholdMemberEntity) {
        if (isValidShasthyaKormiId(member.shasthyaKormiId)) return

        member.shasthyaShebikaId?.takeIf { it > 0L }?.let { ssId ->
            roomHelper
                .getShasthyaShebikaById(ssId)
                ?.shasthyaKormiId
                ?.takeIf { isValidShasthyaKormiId(it) }
                ?.let {
                    member.shasthyaKormiId = it
                    return
                }
        }

        if (shouldApplyLoggedInUserAsKormi()) {
            val userId = SecuredPreference.getUserId()
            if (isValidShasthyaKormiId(userId)) {
                member.shasthyaKormiId = userId
            }
        }
    }

    private suspend fun shouldApplyLoggedInUserAsKormi(): Boolean {
        if (CommonUtils.isFoPoOrChcp()) return false
        val userId = SecuredPreference.getUserId()
        if (!isValidShasthyaKormiId(userId)) return false
        // SS users share the CHW role; their login id matches ShasthyaShebikaEntity.id.
        if (roomHelper.getShasthyaShebikaById(userId) != null) return false
        if (CommonUtils.isSk()) return true
        return SecuredPreference.getRole() == RoleConstant.COMMUNITY_HEALTH_WORKER
    }

    private fun isValidShasthyaKormiId(id: Long?): Boolean = id != null && id > 0L

    private fun applyLocationFromMap(
        householdMemberEntity: HouseholdMemberEntity,
        map: HashMap<String, Any>,
    ) {
        val villageIdFromMap = CommonUtils.getLongOrNull(map[HouseHoldRegistration.VILLAGE_ID])
        if (villageIdFromMap != null) {
            householdMemberEntity.villageId = villageIdFromMap
        }

        val shasthyaShebikaIdFromMap = CommonUtils.getLongOrNull(map[HouseHoldRegistration.SHASTHYA_SHEBIKA_ID])
        if (shasthyaShebikaIdFromMap != null) {
            householdMemberEntity.shasthyaShebikaId = shasthyaShebikaIdFromMap
        }

        val subVillageIdFromMap = CommonUtils.getLongOrNull(map[HouseHoldRegistration.SUB_VILLAGE_ID])
        if (subVillageIdFromMap != null) {
            householdMemberEntity.subVillageId = subVillageIdFromMap
        }

        val shasthyaKormiIdFromMap = CommonUtils.getLongOrNull(map[HouseHoldRegistration.SHASTHYA_KORMI_ID])
        if (isValidShasthyaKormiId(shasthyaKormiIdFromMap)) {
            householdMemberEntity.shasthyaKormiId = shasthyaKormiIdFromMap
        }

        val chiefdomIdFromMap = CommonUtils.getLongOrNull(map[HouseHoldRegistration.CHIEFDOM_ID])
        if (chiefdomIdFromMap != null) {
            householdMemberEntity.chiefdomId = chiefdomIdFromMap
        }
    }

    suspend fun getMemberDetailsByID(memberId: Long): Resource<HouseholdMemberEntity> =
        try {
            val memberEntity = roomHelper.getMemberDetailsByIdWithActiveSs(memberId)
            Resource(state = ResourceState.SUCCESS, data = memberEntity)
        } catch (_: Exception) {
            Resource(state = ResourceState.SUCCESS)
        }

    suspend fun getMemberDetails(memberId: Long): HouseholdMemberEntity = roomHelper.getMemberDetailsByIdWithActiveSs(memberId)

    suspend fun getAssessmentMemberDetails(id: Long): Resource<AssessmentMemberDetails> =
        try {
            val memberEntity = roomHelper.getAssessmentMemberDetails(id)
            Resource(state = ResourceState.SUCCESS, data = memberEntity)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getPatientVisitCountByType(
        type: String,
        hhmLocalId: Long,
    ): MemberClinicalEntity? = roomHelper.getPatientVisitCountByType(type, hhmLocalId)

    suspend fun getPregnancyDetailByPatientId(hhmLocalId: Long): PregnancyDetail? = roomHelper.getPregnancyDetailByPatientId(hhmLocalId)

    suspend fun getChildVisitDetailByPatientId(hhmLocalId: Long): ChildVisitDetail? = roomHelper.getChildVisitDetailByPatientId(hhmLocalId)

    suspend fun updateMemberDeceasedStatus(
        id: Long,
        status: Boolean,
    ) = roomHelper.updateMemberDeceasedStatus(id, status)

    suspend fun changeMemberDetailsToNotSynced(id: Long) {
        roomHelper.changeMemberDetailsToNotSynced(id)
    }

    suspend fun updateMemberDeceasedReason(
        id: Long,
        status: Boolean,
        deceasedReason: String?,
    ) = roomHelper.updateMemberDeceasedReason(id, status, deceasedReason)

    suspend fun getHouseholdHeadPhoneNumber(householdId: Long): String? =
        roomHelper
            .getAllHouseHoldMemberList(householdId)
            .firstOrNull { it.isHouseholdHead && it.isActive }
            ?.phoneNumber
            ?.takeIf { it.isNotBlank() }

    suspend fun updatePregnantStatus(
        memberId: Long,
        isPregnant: Boolean,
    ) = roomHelper.updatePregnantStatus(memberId, isPregnant)

    fun getServiceMembers(
        searchInput: String?,
        filterBySs: List<Long> = emptyList(),
        filterBySubVillages: List<Long> = emptyList(),
        staticFilter: ServiceStaticFilter,
        allowNullHousehold: Boolean = false,
        qrCode: String? = null,
        restrictExternalToSkCreator: Boolean = false,
    ) = roomHelper.getServiceMembers(
        searchInput,
        filterBySs,
        filterBySubVillages,
        staticFilter,
        allowNullHousehold,
        qrCode,
        restrictExternalToSkCreator,
    )

    /**
     * Fetches counts for the given static filters in a single combined query.
     * Dynamic filters match [getServiceMembers].
     */
    suspend fun getServiceMemberCounts(
        filters: List<ServiceStaticFilter>,
        searchInput: String = "",
        filterBySs: List<Long> = emptyList(),
        filterBySubVillages: List<Long> = emptyList(),
        allowNullHousehold: Boolean = false,
        qrCode: String? = null,
        restrictExternalToSkCreator: Boolean = false,
    ): Map<ServiceStaticFilter, Int> =
        roomHelper.getServiceMemberCounts(
            filters = filters,
            searchInput = searchInput,
            filterBySs = filterBySs,
            filterBySubVillages = filterBySubVillages,
            allowNullHousehold = allowNullHousehold,
            qrCode = qrCode,
            restrictExternalToSkCreator = restrictExternalToSkCreator,
        )

    /**
     * Retrieves all National IDs for the specified ID type from the Room database.
     *
     * @param idType The type of ID to filter by.
     * @return A list of National IDs.
     */
    suspend fun getAllNationalIds(idType: String): List<String> = roomHelper.getAllNationalIds(idType)

    suspend fun getPregnancyDetails(id: Long) = roomHelper.getPregnancyDetailByPatientId(id)

    suspend fun getMemberByQRCode(
        qrCode: String,
        memberId: Long?,
    ): List<HouseholdMemberEntity> = roomHelper.getMemberByQRCode(qrCode, memberId)

    fun getMemberWithAssessmentHistory(memberId: Long) = roomHelper.getMemberWithAssessmentHistory(memberId)

    suspend fun mutateAssessmentHistoryVisitDate(
        memberId: Long,
        noOfDays: Int,
    ) = roomHelper.mutateAssessmentHistoryVisitDate(memberId, noOfDays)
}
