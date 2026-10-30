package org.medtroniclabs.uhis.ui.patientEdit.viewModel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.EntityMapper
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.ErrorResponse
import org.medtroniclabs.uhis.data.LocalSpinnerResponse
import org.medtroniclabs.uhis.data.registration.QRCodeRequest
import org.medtroniclabs.uhis.data.registration.QRCodeResponse
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.mappingkey.MemberRegistration
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.network.utils.DoesNetworkHaveInternet
import org.medtroniclabs.uhis.repo.HouseholdMemberRepository
import org.medtroniclabs.uhis.repo.NCDPatientEditRepository
import org.medtroniclabs.uhis.repo.OnBoardingRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class NCDPatientEditViewModel @Inject constructor(
    private val repository: NCDPatientEditRepository,
    private val householdMemberRepository: HouseholdMemberRepository,
    @IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val onBoardingRepo: OnBoardingRepository,
) : BaseViewModel(dispatcherIO) {
    var updatePatientMap = MutableLiveData<Resource<HashMap<String, Any>>>()
    val nationalIdsSet = HashSet<String>()
    var qrCodeValidationResult = MutableLiveData<Resource<QRCodeResponse>>()
    val unionListResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()
    val villageListResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()

    fun prefetchNationalIds() {
        viewModelScope.launch(dispatcherIO) {
            val ids = householdMemberRepository.getAllNationalIds(MemberRegistration.IdType.NATIONAL_ID.value)
            nationalIdsSet.clear()
            nationalIdsSet.addAll(ids)
        }
    }

    /**
     * Loads unions for the nurse's upazila. In this app a union is stored as village.
     */
    fun loadUnionsForNurse() {
        viewModelScope.launch(dispatcherIO) {
            unionListResponse.postLoading()
            val chiefDomId = SecuredPreference.getLong(
                SecuredPreference.EnvironmentKey.DEFAULT_CHIEFDOM_ID_FOR_NURSE.name,
            )
            val unions = onBoardingRepo.getVillageList(chiefDomId)
            unionListResponse.postValue(
                Resource(
                    ResourceState.SUCCESS,
                    LocalSpinnerResponse(UNION_FIELD, unions),
                ),
            )
        }
    }

    /**
     * Loads villages under the selected union. In this app a village is stored as subVillage.
     * "Others" is appended only when the patient was created by a nurse.
     */
    fun loadVillages(
        unionId: Long,
        isCreatedByNurse: Boolean,
    ) {
        viewModelScope.launch(dispatcherIO) {
            villageListResponse.postLoading()
            val villages = onBoardingRepo.getSubVillageByVillageId(unionId)
            val villageOptions =
                if (isCreatedByNurse) {
                    EntityMapper.withOthersVillageOption(villages, unionId)
                } else {
                    villages
                }
            villageListResponse.postValue(
                Resource(
                    ResourceState.SUCCESS,
                    LocalSpinnerResponse(VILLAGE_FIELD, villageOptions),
                ),
            )
        }
    }

    fun ncdUpdatePatientDetail(request: HashMap<String, Any>) {
        viewModelScope.launch(dispatcherIO) {
            updatePatientMap.postLoading()
            setAnalyticsData(
                eventName = AnalyticsDefinedParams.NCD_PATIENT_EDIT,
                isCompleted = true,
            )
            updatePatientMap.postValue(repository.ncdUpdatePatientDetail(request))
        }
    }

    fun validateQRCode(
        context: Context,
        qrCodeValue: String,
    ) {
        try {
            if (DoesNetworkHaveInternet.hasInternetConnection(context)) {
                viewModelScope.launch {
                    qrCodeValidationResult.postLoading()
                    val response = onBoardingRepo.validateQRCodeValidation(QRCodeRequest(qrCodeValue))
                    if (response.isSuccessful) {
                        response.body()?.let { qrCodeResponse ->
                            if (!qrCodeResponse.entity) {
                                qrCodeResponse.qrCode = qrCodeValue
                                qrCodeValidationResult.postSuccess(qrCodeResponse)
                            } else {
                                qrCodeValidationResult.postError(qrCodeResponse.message)
                            }
                        } ?: kotlin.run {
                            qrCodeValidationResult.postError(getErrorMessage(response.errorBody()))
                        }
                    } else {
                        qrCodeValidationResult.postError(getErrorMessage(response.errorBody()))
                    }
                }
            } else {
                qrCodeValidationResult.postError(context.getString(R.string.no_internet_error))
            }
        } catch (_: Exception) {
            // Exception - Catch block
        }
    }

    fun getErrorMessage(errorBody: ResponseBody?): String? {
        if (errorBody == null) {
            return null
        }
        return try {
            val errorResponse =
                Gson().fromJson(errorBody.string(), ErrorResponse::class.java)
            errorResponse?.message
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val UNION_FIELD = "village"
        const val VILLAGE_FIELD = "subVillage"
    }
}
