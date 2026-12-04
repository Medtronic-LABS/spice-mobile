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
import org.medtroniclabs.uhis.common.AppConstants
import org.medtroniclabs.uhis.common.EntityMapper
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.ErrorResponse
import org.medtroniclabs.uhis.data.LocalSpinnerResponse
import org.medtroniclabs.uhis.data.registration.QRCodeRequest
import org.medtroniclabs.uhis.data.registration.QRCodeResponse
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.network.utils.DoesNetworkHaveInternet
import org.medtroniclabs.uhis.repo.HouseholdMemberRepository
import org.medtroniclabs.uhis.repo.NCDPatientEditRepository
import org.medtroniclabs.uhis.repo.OnBoardingRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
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

    /** ERROR + duplicate map from validate 409 → fragment shows [DuplicationNudgeDialog]. */
    var duplicationNudgeResponse = MutableLiveData<Resource<HashMap<String, Any>>>()

    /** Set by dialog Proceed; next [ncdUpdatePatientDetail] skips validate and calls update. */
    var isFromProceedDuplicate = false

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

    /**
     * Saves bio-data via patient/update.
     * If National ID is new or changed (and the ID type is not "Not available"): validate-duplicate-nudge first
     * (same API as enroll).
     * Dialog Proceed sets [isFromProceedDuplicate] and re-submits the form (enroll-style).
     */
    fun ncdUpdatePatientDetail(
        request: HashMap<String, Any>,
        originalIdentityValue: String? = null,
    ) {
        viewModelScope.launch(dispatcherIO) {
            updatePatientMap.postLoading()

            // Proceed path: skip validate, update this patient only.
            if (isFromProceedDuplicate) {
                isFromProceedDuplicate = false
                savePatientDetail(request)
                return@launch
            }

            // Validate only when the ID type is not "Not available" and the NID is new or changed.
            val newIdentity = extractBioDataValue(request, DefinedParams.IDENTITY_VALUE)
            val needsValidate =
                !extractBioDataValue(request, DefinedParams.IDENTITY_TYPE).equals(DefinedParams.NA, ignoreCase = true) &&
                    !newIdentity.isNullOrBlank() &&
                    !newIdentity.equals(originalIdentityValue?.trim().orEmpty(), ignoreCase = true)

            // "Not available", or NID unchanged (or empty): save without validate.
            if (!needsValidate) {
                savePatientDetail(request)
                return@launch
            }

            try {
                // Same helpers enroll uses: map → JSON string → JsonObject.
                val requestJson = StringConverter.convertGivenMapToString(request)
                if (requestJson.isNullOrBlank()) {
                    updatePatientMap.postValue(Resource(state = ResourceState.ERROR))
                    return@launch
                }
                val validateBody = StringConverter.getJsonObject(requestJson)
                // Validate API expects the member FHIR id as a top-level `id`. It is the same
                // value already sent as memberReference. Added here so update body is unchanged.
                (request[AssessmentDefinedParams.memberReference] as? String)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { validateBody.addProperty(DefinedParams.ID, it) }
                val validateResponse = onBoardingRepo.validatePatient(validateBody)
                when {
                    validateResponse.isSuccessful && validateResponse.body()?.status == true -> {
                        savePatientDetail(request)
                    }

                    validateResponse.code() == AppConstants.CONFLICT_ERROR_CODE -> {
                        // Open duplicate dialog; do not call update yet.
                        val duplicateEntity =
                            StringConverter.getDuplicatePatientMap(validateResponse.errorBody())
                        duplicationNudgeResponse.postValue(
                            Resource(state = ResourceState.ERROR, data = duplicateEntity),
                        )
                    }

                    else -> {
                        updatePatientMap.postValue(
                            Resource(
                                state = ResourceState.ERROR,
                                message = getErrorMessage(validateResponse.errorBody()),
                            ),
                        )
                    }
                }
            } catch (_: Exception) {
                updatePatientMap.postValue(Resource(state = ResourceState.ERROR))
            }
        }
    }

    /**
     * Logs the analytics event and posts the bio-data to patient/update.
     */
    private suspend fun savePatientDetail(request: HashMap<String, Any>) {
        setAnalyticsData(
            eventName = AnalyticsDefinedParams.NCD_PATIENT_EDIT,
            isCompleted = true,
        )
        updatePatientMap.postValue(repository.ncdUpdatePatientDetail(request))
    }

    /**
     * Reads [key] (for example identityType or identityValue) from bioData in the grouped
     * update body, or from the top-level map when bioData does not have it.
     */
    private fun extractBioDataValue(
        request: HashMap<String, Any>,
        key: String,
    ): String? {
        val fromBio =
            (request[DefinedParams.BIO_DATA] as? Map<*, *>)
                ?.get(key)
                ?.toString()
                ?.trim()
        if (!fromBio.isNullOrBlank()) return fromBio
        return request[key]?.toString()?.trim()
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
