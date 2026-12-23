package org.medtroniclabs.uhis.repo

import android.content.Context
import androidx.lifecycle.LiveData
import dagger.hilt.android.qualifiers.ApplicationContext
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.ConsentFormType
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.LocalSpinnerResponse
import org.medtroniclabs.uhis.data.offlinesync.model.HouseholdMemberWithTb
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.dao.HouseholdSortOrder
import org.medtroniclabs.uhis.db.entity.ConsentForm
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.db.entity.HouseholdEntity
import org.medtroniclabs.uhis.db.entity.HouseholdMemberEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.db.response.HouseHoldEntityWithLastActivity
import org.medtroniclabs.uhis.formgeneration.source.FormSourceLoader
import org.medtroniclabs.uhis.formgeneration.source.FormSourcePolicy
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration
import org.medtroniclabs.uhis.model.household.HouseHoldFilterUiData
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import java.util.UUID
import javax.inject.Inject

class HouseHoldRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private var roomHelper: RoomHelper,
    private val analyticsRepository: AnalyticsRepository,
) {
    suspend fun getHouseHoldDetailsById(houseHoldId: Long) = roomHelper.getHouseHoldDetailsById(houseHoldId)

    suspend fun getHouseHoldDetailsByIdWithActiveSs(houseHoldId: Long) = roomHelper.getHouseHoldDetailsByIdWithActiveSs(houseHoldId)

    suspend fun getAllHouseHoldMemberList(houseHoldId: Long): ArrayList<HouseholdMemberEntity> = roomHelper.getAllHouseHoldMemberList(houseHoldId)

    fun getFilteredHouseholdsLiveData(
        searchTerm: String,
        ssIds: List<Long>,
        subVillageIds: List<Long> = emptyList(),
        sortOrder: HouseholdSortOrder = HouseholdSortOrder.DEFAULT,
    ): LiveData<List<HouseHoldEntityWithLastActivity>> =
        roomHelper.getFilteredHouseholdsLiveData(
            searchInput = searchTerm,
            filterBySs = ssIds,
            filterBySubVillages = subVillageIds,
            sortOrder = sortOrder,
        )

    /**
     * Returns the JSON of one form: the server copy when the form is switched to the server and the copy is
     * safe, otherwise the bundled copy (UHIS-3404). Nothing changes for a form still set to the bundled copy.
     *
     * @param formType the form type in [FormSourcePolicy]
     * @param assetName the bundled asset, without `.json`
     * @return the form JSON to render
     */
    private suspend fun loadForm(
        formType: String,
        assetName: String,
    ): FormEntity = FormSourceLoader.load(formType, assetName, context.assets, roomHelper, analyticsRepository)

    suspend fun getFormData(formType: String): Resource<FormEntity> =
        try {
            val response = when (formType) {
                DefinedParams.HOUSEHOLD_MEMBER_REGISTRATION -> {
                    loadForm(FormSourcePolicy.HOUSEHOLD_MEMBER_REGISTRATION, DefinedParams.HOUSEHOLD_MEMBER_REGISTRATION_FORM)
                }

                DefinedParams.EXTERNAL_MEMBER_REGISTRATION -> {
                    loadForm(FormSourcePolicy.EXTERNAL_MEMBER_REGISTRATION, DefinedParams.EXTERNAL_MEMBER_REGISTRATION)
                }

                DefinedParams.HOUSEHOLD_REGISTRATION -> {
                    loadForm(FormSourcePolicy.HOUSEHOLD_REGISTRATION, DefinedParams.HOUSEHOLD_REGISTRATION)
                }

                else -> {
                    roomHelper.getFormData(formType)
                }
            }
            Resource(state = ResourceState.SUCCESS, data = response)
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /** FO/PO Services filter: Shasthya Kormi list for the SK spinner (SS loads after a Kormi is chosen). */
    suspend fun getHouseHoldFilterUiDataForServiceRecipient(): Resource<HouseHoldFilterUiData> =
        try {
            Resource(
                state = ResourceState.SUCCESS,
                HouseHoldFilterUiData(skList = roomHelper.getAllShasthyaKormis()),
            )
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /** FO/PO Services filter: SK + SS for the selected Kormi (sub-villages load on SS selection in the UI). */
    suspend fun getHouseHoldFilterUiDataForShasthyaKormi(kormiId: Long): Resource<HouseHoldFilterUiData> =
        try {
            Resource(
                state = ResourceState.SUCCESS,
                HouseHoldFilterUiData(
                    ssList = roomHelper.getShasthyaShebikaByShasthyaKormiId(kormiId),
                    skList = roomHelper.getAllShasthyaKormis(),
                ),
            )
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun createOrUpdateHouseHoldEntity(
        map: HashMap<String, Any>,
        entity: HouseholdEntity? = null,
        formVersion: Long? = null,
    ): HouseholdEntity {
        val householdEntity = entity ?: HouseholdEntity()
        householdEntity.formVersion = formVersion

        val householdName = map[HouseHoldRegistration.HOUSEHOLD_NAME]
        var nameFromMap = CommonUtils.getStringOrEmptyString(householdName)
        // If updating and household name is not provided or empty, get it from household head member
        if (entity != null && nameFromMap.isEmpty()) {
            val householdHeadMember = getAllHouseHoldMemberList(entity.id)
                .firstOrNull { it.isHouseholdHead && it.isActive }
            householdHeadMember?.let {
                nameFromMap = it.name
            }
        }
        householdEntity.name = nameFromMap

        val villageID = map[HouseHoldRegistration.VILLAGE_ID]
        val villageLongID = CommonUtils.getLongOrNull(villageID) ?: 0
        householdEntity.villageId = villageLongID

        val shasthyaShebikaId = map[HouseHoldRegistration.SHASTHYA_SHEBIKA_ID]
        householdEntity.shasthyaShebikaId = CommonUtils.getLongOrNull(shasthyaShebikaId)

        val subVillageId = map[HouseHoldRegistration.SUB_VILLAGE_ID]
        householdEntity.subVillageId = CommonUtils.getLongOrNull(subVillageId)

        val householdType = map[HouseHoldRegistration.HOUSEHOLD_TYPE]
        householdEntity.householdType = CommonUtils.getStringOrEmptyString(householdType).takeIf { it.isNotEmpty() }

        val monthlyIncomeRange = map[HouseHoldRegistration.MONTHLY_INCOME_RANGE]
        householdEntity.monthlyIncomeRange = CommonUtils.getStringOrEmptyString(monthlyIncomeRange).takeIf { it.isNotBlank() }

        val occupation = map[HouseHoldRegistration.HOUSEHOLD_HEAD_OCCUPATION]
        householdEntity.householdHeadOccupation = CommonUtils.getStringOrEmptyString(occupation).takeIf { it.isNotEmpty() }

        val otherOccupation = map[HouseHoldRegistration.OTHER_OCCUPATION]
        householdEntity.otherOccupation = CommonUtils.getStringOrEmptyString(otherOccupation).takeIf { it.isNotEmpty() }

        val currentTime = System.currentTimeMillis()

        if (entity != null) {
            householdEntity.sync_status = OfflineSyncStatus.NotSynced

            val noOfPeople = map[HouseHoldRegistration.NO_OF_PEOPLE] ?: map[HouseHoldRegistration.TOTAL_MEMBERS]
            householdEntity.noOfPeople = checkHeadCountOfHouseHold(CommonUtils.getIntegerOrNull(noOfPeople) ?: 0, getMemberCountPerHouseHold(entity.id))

            val disabilityPersonsCount = map[HouseHoldRegistration.ID_DISABILITY_PERSONS_COUNT]
            householdEntity.disabilityPersonsCount =
                checkHeadCountOfHouseHold(CommonUtils.getIntegerOrNull(disabilityPersonsCount) ?: 0, getDisabilityMembersCountPerHousehold(entity.id))
        } else {
            householdEntity.createdAt = currentTime
            // Same as member create — stamp logged-in Spice user as creator.
            householdEntity.createdBy = SecuredPreference.getUserId()
            // Use household number from form if provided, otherwise generate new one
            val householdNumberFromForm = map[HouseHoldRegistration.HOUSEHOLD_NUMBER]
            householdEntity.householdNo = householdNumberFromForm as? String
                ?: // Fallback: generate if not provided (shouldn't happen if form is populated correctly)
                "HH${System.currentTimeMillis()}"
            val noOfPeople = map[HouseHoldRegistration.NO_OF_PEOPLE] ?: map[HouseHoldRegistration.TOTAL_MEMBERS]
            householdEntity.noOfPeople = CommonUtils.getIntegerOrNull(noOfPeople) ?: 0

            val disabilityPersonsCount = map[HouseHoldRegistration.ID_DISABILITY_PERSONS_COUNT]
            householdEntity.disabilityPersonsCount = CommonUtils.getIntegerOrNull(disabilityPersonsCount) ?: 0
        }
        householdEntity.updatedAt = currentTime
        // New txnId on every create/edit so interrupted sync retries can be deduped server-side.
        householdEntity.txnId = UUID.randomUUID().toString()
        return householdEntity
    }

    suspend fun insertHouseHoldEntity(householdEntity: HouseholdEntity): Long = roomHelper.saveHouseHoldEntry(householdEntity)

    suspend fun getShasthyaShebikasByKormiId(shasthyaKormiId: Long): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getShasthyaShebikaByShasthyaKormiId(shasthyaKormiId)
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse("shasthya_shebika_id", response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getAllShasthyaKormisSpinner(): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getAllShasthyaKormis()
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse("shasthya_kormi_id", response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getSubVillagesByShasthyaShebikaId(shasthyaShebikaId: Long): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getSubVillagesByShasthyaShebikaId(shasthyaShebikaId)
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse("sub_village_id", response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /**
     * CHCP registration drives the Union -> Sub-village cascade directly (no Shasthya
     * Kormi/Shebika), so sub-villages are resolved by their parent Union [villageId].
     */
    suspend fun getSubVillagesByVillageId(villageId: Long): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getSubVillage(villageId)
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse("sub_village_id", response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun updateHouseHoldEntity(householdEntity: HouseholdEntity) {
        roomHelper.updateHousehold(householdEntity)
    }

    private fun checkHeadCountOfHouseHold(
        givenHeadCount: Int,
        memberCount: Int,
    ): Int =
        if (memberCount > givenHeadCount) {
            memberCount
        } else {
            givenHeadCount
        }

    /**
     * FO member registration: the user's Upazilas (chiefdoms)
     */
    suspend fun getChiefdoms(tag: String): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getAllChiefDoms()
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse(tag, response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    /**
     * FO member registration: the Unions of the selected Upazila [chiefdomId].
     */
    suspend fun getVillagesByChiefdomId(
        chiefdomId: Long,
        tag: String,
    ): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getVillageList(chiefdomId)
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse(tag, response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getUserVillages(tag: String): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getAllVillageEntity()
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse(tag, response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getUserLinkedVillages(tag: String): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getAllLinkedVillageEntity()
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse(tag, response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getGuardianMembers(
        tag: String,
        hhId: Long,
        hhmId: Long,
    ): Resource<LocalSpinnerResponse> =
        try {
            val response = roomHelper.getOtherHouseholdExcludeTBPatient(hhId, hhmId)
            Resource(state = ResourceState.SUCCESS, LocalSpinnerResponse(tag, response))
        } catch (_: Exception) {
            Resource(state = ResourceState.ERROR)
        }

    suspend fun getVillageByID(villageId: Long): Resource<VillageEntity> {
        val response = roomHelper.getVillageByID(villageId)
            ?: return Resource(state = ResourceState.ERROR)
        return Resource(state = ResourceState.SUCCESS, data = response)
    }

    suspend fun getMemberCountPerHouseHold(householdId: Long): Int = roomHelper.getMemberCountPerHouseHold(householdId)

    suspend fun getDisabilityMembersCountPerHousehold(householdId: Long): Int = roomHelper.getDisabilityMembersCountForHousehold(householdId)

    suspend fun getUnSyncedHouseholdCount(): Int = roomHelper.getUnSyncedHouseholdCount()

    suspend fun getUnSyncedHouseholdMemberCount(): Int = roomHelper.getUnSyncedHouseholdMemberCount()

    fun getHouseholdCardDetailLiveData(id: Long): LiveData<List<HouseHoldEntityWithLastActivity>> =
        roomHelper.getFilteredHouseholdsLiveData(
            searchInput = "",
            filterByHhIds = listOf(id),
        )

    fun getAllHouseHoldMembersLiveData(hhId: Long): LiveData<List<HouseholdMemberWithTb>> = roomHelper.getAllHouseHoldMembersLiveData(hhId)

    suspend fun getConsentForm(): ConsentForm? =
        if (CommonUtils.parseUserLocale() == DefinedParams.EN) {
            roomHelper.getConsentFormByType(ConsentFormType.Household)
        } else {
            roomHelper.getConsentFormByType(ConsentFormType.HouseHoldCulture)
        }

    suspend fun getHouseholdsCountBasedSubVillage(subVillageId: Long) = roomHelper.getHouseholdsCountBasedSubVillage(subVillageId)

    /**
     * Returns true when any compared business field differs.
     */
    fun hasMeaningfulHouseholdChanges(
        before: HouseholdEntity,
        after: HouseholdEntity,
    ): Boolean {
        if (before.name != after.name) return true
        if (before.villageId != after.villageId) return true
        if (before.shasthyaShebikaId != after.shasthyaShebikaId) return true
        if (before.subVillageId != after.subVillageId) return true
        if (before.householdType != after.householdType) return true
        if (before.monthlyIncomeRange != after.monthlyIncomeRange) return true
        if (before.householdHeadOccupation != after.householdHeadOccupation) return true
        if (before.otherOccupation != after.otherOccupation) return true
        if (before.noOfPeople != after.noOfPeople) return true
        if (before.disabilityPersonsCount != after.disabilityPersonsCount) return true
        return false
    }
}
