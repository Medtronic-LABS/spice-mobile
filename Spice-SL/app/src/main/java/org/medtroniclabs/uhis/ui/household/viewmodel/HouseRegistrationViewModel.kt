package org.medtroniclabs.uhis.ui.household.viewmodel

import android.location.Location
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.LocalSpinnerResponse
import org.medtroniclabs.uhis.db.entity.FormEntity
import org.medtroniclabs.uhis.db.entity.HouseholdEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaKormiEntity
import org.medtroniclabs.uhis.db.entity.ShasthyaShebikaEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams.NOT_AVAILABLE_SHASTHYA_ID
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration
import org.medtroniclabs.uhis.mappingkey.MemberRegistration.ID_GUARDIAN
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.repo.HouseHoldRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class HouseRegistrationViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val houseHoldRepository: HouseHoldRepository,
) : BaseViewModel(dispatcherIO) {
    var houseHoldRegistrationLiveData = MutableLiveData<Resource<Long>>()
    var isMemberRegistration: Boolean = false
    var householdEntityDetail: HouseholdEntity? = null
    var isCreateHouseholdForPhu: Boolean = false
    val formLayoutsLiveData = MutableLiveData<Resource<FormEntity>>()
    var houseHoldUpdateLiveData = MutableLiveData<Resource<Long>>()
    val houseHoldDetailLiveData = MutableLiveData<Resource<HouseholdEntity>>()
    var householdId: Long = -1L
    var villageListResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var memberVillageListResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var shasthyaShebikaListResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var shasthyaKormiListResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var subVillageListResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var chiefdomListResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var guardianMembers = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var memberID: Long = -1L
    private var lastLocation: Location? = null
    var eventName: String = ""

    /**
     * Selected sub village
     */
    var selectedSubVillageId: Long = -1

    var signatureFilename: String? = null
    var initialValue: String? = null
    val generatedHouseholdNumberLiveData = MutableLiveData<String>()

    /**
     * Generates household number in the format HH<current count of households based on subvillage + 1>
     */
    fun generateHouseholdNumber() {
        viewModelScope.launch(dispatcherIO) {
            val currentHouseholdsCount = houseHoldRepository.getHouseholdsCountBasedSubVillage(selectedSubVillageId)
            val householdNumber = "HH${currentHouseholdsCount + 1}"
            generatedHouseholdNumberLiveData.postValue(householdNumber)
        }
    }

    fun getFormData(formType: String) {
        viewModelScope.launch(dispatcherIO) {
            formLayoutsLiveData.postLoading()
            formLayoutsLiveData.postValue(houseHoldRepository.getFormData(formType))
        }
    }

    fun loadDataCacheByType(
        type: String,
        tag: String,
    ) {
        viewModelScope.launch(dispatcherIO) {
            when (type) {
                HouseHoldRegistration.VILLAGE_ID -> {
                    villageListResponse.postLoading()
                    villageListResponse.postValue(houseHoldRepository.getUserVillages(tag))
                }
            }
        }
    }

    fun loadVillageDataCacheByType(
        type: String,
        tag: String,
    ) {
        viewModelScope.launch(dispatcherIO) {
            when (type) {
                HouseHoldRegistration.VILLAGE_ID -> {
                    memberVillageListResponse.postLoading()
                    memberVillageListResponse.postValue(houseHoldRepository.getUserLinkedVillages(tag))
                }

                ID_GUARDIAN -> {
                    guardianMembers.postLoading()
                    guardianMembers.postValue(houseHoldRepository.getGuardianMembers(tag, householdId, memberID))
                }
            }
        }
    }

    fun loadShasthyaShebikaDataCacheByType() {
        viewModelScope.launch(dispatcherIO) {
            val userId = SecuredPreference.getUserId()
            shasthyaShebikaListResponse.postLoading()
            shasthyaShebikaListResponse.postValue(houseHoldRepository.getShasthyaShebikasByKormiId(userId))
        }
    }

    /**
     * Loads all SKs. When [notAvailableLabel] is given (service forms), a last "Not available"
     * option with id [NOT_AVAILABLE_SHASTHYA_ID] is appended.
     */
    fun loadAllShasthyaKormis(notAvailableLabel: String? = null) {
        viewModelScope.launch(dispatcherIO) {
            shasthyaKormiListResponse.postLoading()
            val result = houseHoldRepository.getAllShasthyaKormisSpinner()
            shasthyaKormiListResponse.postValue(
                withNotAvailableOption(result, notAvailableLabel) {
                    ShasthyaKormiEntity(id = NOT_AVAILABLE_SHASTHYA_ID, firstName = it, lastName = "")
                },
            )
        }
    }

    /**
     * Loads the SSs under [kormiId]. When [notAvailableLabel] is given (service forms), a last
     * "Not available" option with id [NOT_AVAILABLE_SHASTHYA_ID] is appended.
     */
    fun loadShasthyaShebikaForKormiId(
        kormiId: Long,
        notAvailableLabel: String? = null,
    ) {
        viewModelScope.launch(dispatcherIO) {
            shasthyaShebikaListResponse.postLoading()
            val result = houseHoldRepository.getShasthyaShebikasByKormiId(kormiId)
            shasthyaShebikaListResponse.postValue(
                withNotAvailableOption(result, notAvailableLabel) {
                    ShasthyaShebikaEntity(id = NOT_AVAILABLE_SHASTHYA_ID, name = it)
                },
            )
        }
    }

    /**
     * Appends the "Not available" entity built by [createEntity] to a successful SK/SS list result,
     * unless [notAvailableLabel] is null.
     */
    private fun withNotAvailableOption(
        result: Resource<LocalSpinnerResponse>,
        notAvailableLabel: String?,
        createEntity: (String) -> Any,
    ): Resource<LocalSpinnerResponse> {
        val data = result.data
        if (notAvailableLabel == null || result.state != ResourceState.SUCCESS || data == null) return result
        val list = (data.response as? List<*>).orEmpty() + createEntity(notAvailableLabel)
        return Resource(state = ResourceState.SUCCESS, data = data.copy(response = list))
    }

    /**
     * FO registration loads the user's Upazilas for the Upazila -> Union -> Village cascade.
     */
    fun loadChiefdoms() {
        viewModelScope.launch(dispatcherIO) {
            chiefdomListResponse.postLoading()
            chiefdomListResponse.postValue(houseHoldRepository.getChiefdoms(HouseHoldRegistration.CHIEFDOM_ID))
        }
    }

    /**
     * FO registration loads the Unions of the selected Upazila [chiefdomId].
     */
    fun loadVillagesByChiefdomId(chiefdomId: Long) {
        viewModelScope.launch(dispatcherIO) {
            villageListResponse.postLoading()
            villageListResponse.postValue(
                houseHoldRepository.getVillagesByChiefdomId(chiefdomId, HouseHoldRegistration.VILLAGE_ID),
            )
        }
    }

    suspend fun getVillageEntity(villageId: Long): VillageEntity? = houseHoldRepository.getVillageByID(villageId).data

    fun loadSubVillageDataCacheByType(shasthyaShebikaId: Long) {
        viewModelScope.launch(dispatcherIO) {
            subVillageListResponse.postLoading()
            subVillageListResponse.postValue(houseHoldRepository.getSubVillagesByShasthyaShebikaId(shasthyaShebikaId))
        }
    }

    /**
     * CHCP registration loads sub-villages directly from the selected Union ([villageId])
     * instead of via a Shasthya Shebika.
     */
    fun loadSubVillageByVillageId(villageId: Long) {
        viewModelScope.launch(dispatcherIO) {
            subVillageListResponse.postLoading()
            subVillageListResponse.postValue(houseHoldRepository.getSubVillagesByVillageId(villageId))
        }
    }

    fun registerHousehold(map: HashMap<String, Any>) {
        val formVersion = formLayoutsLiveData.value?.data?.version
        viewModelScope.launch(dispatcherIO) {
            try {
                houseHoldRegistrationLiveData.postLoading()
                householdEntityDetail = houseHoldRepository.createOrUpdateHouseHoldEntity(map, formVersion = formVersion)
                houseHoldRegistrationLiveData.postSuccess()
            } catch (_: Exception) {
                houseHoldRegistrationLiveData.postError()
            }
        }
    }

    fun updateHousehold(map: HashMap<String, Any>) {
        val formVersion = formLayoutsLiveData.value?.data?.version
        viewModelScope.launch(dispatcherIO) {
            try {
                houseHoldUpdateLiveData.postLoading()
                val detail = householdEntityDetail ?: run {
                    houseHoldUpdateLiveData.postError()
                    return@launch
                }
                // Intentionally the raw stamped SS (not getHouseHoldDetailsByIdWithActiveSs), since
                // "detail" (and therefore the form) was loaded with the sub-village's current active
                // SS. Diffing against the raw value here means a reassigned SS alone is detected as a
                // meaningful change, so pressing update still persists the current SS even if the user
                // changes nothing else on the form.
                val before = houseHoldRepository.getHouseHoldDetailsById(detail.id)
                val householdEntity =
                    houseHoldRepository.createOrUpdateHouseHoldEntity(map, detail, formVersion = formVersion)
                if (houseHoldRepository.hasMeaningfulHouseholdChanges(before, householdEntity)) {
                    houseHoldRepository.updateHouseHoldEntity(householdEntity)
                } else {
                    householdEntityDetail = before
                }
                houseHoldUpdateLiveData.postSuccess()
            } catch (_: Exception) {
                houseHoldUpdateLiveData.postError()
            }
        }
    }

    fun getHouseholdDetailsByID(houseHoldId: Long) {
        try {
            viewModelScope.launch(dispatcherIO) {
                houseHoldDetailLiveData.postLoading()
                householdEntityDetail = houseHoldRepository.getHouseHoldDetailsByIdWithActiveSs(houseHoldId)
                houseHoldDetailLiveData.postSuccess(householdEntityDetail)
            }
        } catch (_: Exception) {
            houseHoldDetailLiveData.postError()
        }
    }

    fun setCurrentLocation(location: Location) {
        this.lastLocation = location
    }

    fun getCurrentLocation(): Location? = this.lastLocation
}
