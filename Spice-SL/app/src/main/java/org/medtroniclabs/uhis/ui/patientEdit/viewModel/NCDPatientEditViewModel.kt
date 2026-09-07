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
import org.medtroniclabs.uhis.data.ErrorResponse
import org.medtroniclabs.uhis.data.registration.QRCodeRequest
import org.medtroniclabs.uhis.data.registration.QRCodeResponse
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.mappingkey.MemberRegistration
import org.medtroniclabs.uhis.network.resource.Resource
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

    fun prefetchNationalIds() {
        viewModelScope.launch(dispatcherIO) {
            val ids = householdMemberRepository.getAllNationalIds(MemberRegistration.IdType.NATIONAL_ID.value)
            nationalIdsSet.clear()
            nationalIdsSet.addAll(ids)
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
}
