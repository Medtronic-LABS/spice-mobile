package org.medtroniclabs.uhis.ui.member

import android.location.Location
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams.HouseholdHead
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.db.entity.HouseholdEntity
import org.medtroniclabs.uhis.db.entity.HouseholdMemberEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams.HOUSEHOLD_HEAD_RELATIONSHIP
import org.medtroniclabs.uhis.mappingkey.MemberRegistration
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.repo.HouseHoldRepository
import org.medtroniclabs.uhis.repo.HouseholdMemberRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@HiltViewModel
class MemberRegistrationViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val memberRegistrationRepository: HouseholdMemberRepository,
    private val houseHoldRepository: HouseHoldRepository,
) : BaseViewModel(dispatcherIO) {
    var selectedHouseholdId: Long = -1L
    var memberRegistrationLiveData = MutableLiveData<Resource<Long>>()
    var startAssessment: Boolean? = null
    val memberDetailsLiveData = MutableLiveData<Resource<HouseholdMemberEntity>>()
    val formLayoutsLiveData = MutableLiveData<Resource<FormEntity>>()
    var addNewMember: Boolean = false
    var memberDob: String? = null
    var householdHeadPhoneNumber: String? = null
    private val householdBundleSaveStarted = AtomicBoolean(false)
    private val memberSaveStarted = AtomicBoolean(false)

    /**
     * Set of National IDs already registered in the database.
     */
    val nationalIdsSet = HashSet<String>()

    /**
     * Set of BRNs already registered in the database.
     */
    val brnIdsSet = HashSet<String>()

    /**
     * Loads the Household Head's phone number for the given household.
     *
     * This is used to autofill the mobile number when a member selects
     * "Head of Household" as the Mobile Number Category.
     *
     */
    fun loadHouseholdHeadPhone(householdId: Long?) {
        if (householdId == null || householdId == -1L) {
            householdHeadPhoneNumber = null
            return
        }
        viewModelScope.launch(dispatcherIO) {
            householdHeadPhoneNumber = memberRegistrationRepository.getHouseholdHeadPhoneNumber(householdId)
        }
    }

    fun getFormData(formType: String) {
        viewModelScope.launch(dispatcherIO) {
            // First, try to load from database (FormEntity table)
            val dbResult = houseHoldRepository.getFormData(formType)
            formLayoutsLiveData.postValue(dbResult)
        }
    }

    fun getMemberDetailsByID(memberId: Long) {
        if (memberId == -1L) {
            return
        }
        viewModelScope.launch(dispatcherIO) {
            memberDetailsLiveData.postLoading()
            memberDetailsLiveData.postValue(memberRegistrationRepository.getMemberDetailsByID(memberId))
        }
    }

    fun registerHouseThenMember(
        householdEntity: HouseholdEntity,
        memberResultMap: HashMap<String, Any>,
        location: Location?,
    ) {
        // Keep the household and head member in one save attempt when Submit fires twice.
        if (!householdBundleSaveStarted.compareAndSet(false, true)) {
            return
        }

        memberRegistrationLiveData.postLoading()
        viewModelScope.launch(dispatcherIO) {
            try {
                location?.let {
                    householdEntity.latitude = it.latitude
                    householdEntity.longitude = it.longitude
                }

                // Update household name with member name if it's the household head
                val memberName = memberResultMap[MemberRegistration.NAME]
                if (memberName != null) {
                    householdEntity.name = CommonUtils.getStringOrEmptyString(memberName)
                    // Set isHouseholdHead to true when updating household name with member name
                    memberResultMap[MemberRegistration.IS_HOUSEHOLD_HEAD] = true
                }

                val houseHoldId = houseHoldRepository.insertHouseHoldEntity(householdEntity)

                // Update Relation Household Head
                memberResultMap[HOUSEHOLD_HEAD_RELATIONSHIP] = HouseholdHead

                registerMember(
                    memberResultMap,
                    houseHoldId,
                    location,
                )
            } catch (e: Exception) {
                householdBundleSaveStarted.set(false)
                memberRegistrationLiveData.postError(e.message)
            }
        }
    }

    fun registerMember(
        map: HashMap<String, Any>,
        householdId: Long?,
        location: Location?,
        editMemberId: Long? = null,
    ) {
        // A second callback must not create another member or repeat an edit in this form session.
        if (!memberSaveStarted.compareAndSet(false, true)) {
            return
        }

        val formVersion = formLayoutsLiveData.value?.data?.version
        memberRegistrationLiveData.postLoading()
        viewModelScope.launch(dispatcherIO) {
            try {
                selectedHouseholdId = householdId ?: -1L
                memberDob = if (map.containsKey(MemberRegistration.DATE_OF_BIRTH)) {
                    CommonUtils.getStringOrEmptyString(map[MemberRegistration.DATE_OF_BIRTH])
                } else {
                    null
                }
                // If the live data value is null for some reason, fetch the details again
                val existingEntity = memberDetailsLiveData.value?.data
                    ?: editMemberId?.let { id ->
                        memberRegistrationRepository.getMemberDetails(id)
                    }
                val memberId = memberRegistrationRepository.registerMember(
                    map,
                    householdId,
                    existingEntity,
                    location = location,
                    formVersion = formVersion,
                )
                memberRegistrationLiveData.postSuccess(memberId)
            } catch (e: Exception) {
                memberSaveStarted.set(false)
                memberRegistrationLiveData.postError(e.message)
            }
        }
    }

    /**
     * Fetches all National IDs and BRNs from the database and updates [nationalIdsSet] / [brnIdsSet].
     */
    fun prefetchNationalIdsAndBrns() {
        viewModelScope.launch(dispatcherIO) {
            val nationalIds =
                memberRegistrationRepository.getAllNationalIds(MemberRegistration.IdType.NATIONAL_ID.value)
            val brnIds = memberRegistrationRepository.getAllNationalIds(MemberRegistration.IdType.BRN.value)
            nationalIdsSet.clear()
            nationalIdsSet.addAll(nationalIds)
            brnIdsSet.clear()
            brnIdsSet.addAll(brnIds)
        }
    }

    val isValidQRLiveData = MutableLiveData<Resource<Pair<Boolean, String>>>()

    fun validateQRCodeLocally(
        qrCode: String,
        memberId: Long?,
    ) {
        viewModelScope.launch(dispatcherIO) {
            isValidQRLiveData.postLoading()
            val list = memberRegistrationRepository.getMemberByQRCode(qrCode, memberId)
            if (list.isNotEmpty()) {
                isValidQRLiveData.postSuccess(Pair(false, qrCode))
            } else {
                isValidQRLiveData.postSuccess(Pair(true, qrCode))
            }
        }
    }
}
