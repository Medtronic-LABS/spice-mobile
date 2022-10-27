package com.medtroniclabs.spice.ui.medicalreview.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.db.tables.*
import com.medtroniclabs.spice.di.IoDispatcher
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams.SIGN_SUFFIX
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@HiltViewModel
class MedicalReviewBaseViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @IoDispatcher private val dispatcherIO: CoroutineDispatcher
    ) :
    ViewModel() {

    @Inject
    lateinit var connectivityManager: ConnectivityManager
    var origin: String? = null
    val comorbidityListResponse = MutableLiveData<List<ComorbidityEntity>>()
    val complicationListResponse = MutableLiveData<List<ComplicationEntity>>()
    val lifeStyleListResponse = MutableLiveData<List<LifestyleEntity>>()
    var lifeStyleListUIModel: List<LifeStyleUIModel>? = null
    val currentMedicationResponse = MutableLiveData<List<CurrentMedicationEntity>>()
    val physicalExaminationResponse = MutableLiveData<List<PhysicalExaminationEntity>>()
    val chiefCompliants = MutableLiveData<List<ComplaintsEntity>>()
    val validateValues = MutableLiveData<Int>()
    val createFirstMedicalReviewResponse = MutableLiveData<Resource<InitialEncounterResponse>>()
    val continuousMedicalReviewResponse = MutableLiveData<Resource<InitialEncounterResponse>>()
    val initialEncounterRequest = InitialEncounterRequest()
    val continuousMedicalRequest = CreateContinuousMedicalRequest()
    val diagnosisListResponse = MutableLiveData<List<DiagnosisEntity>>()
    var ShowContinuousMedicalReview: Boolean = false
    var medicalReViewRequest: MedicalReviewBaseRequest? = null
    val postSignatureSuccessResponse = MutableLiveData<Resource<Map<String, Any>>>()
    val badgeCountResponse = MutableLiveData<Resource<BadgeResponseModel>>()
    val medicalReviewEditModel : MedicalReviewEditModel = MedicalReviewEditModel()
    var complaintsList: ArrayList<String> = ArrayList()
    var physicalExamsList: ArrayList<String> = ArrayList()
    var validateFlg = MutableLiveData<Int>()
    var patientTrackId = ""

    fun getComorbidityList() {
        viewModelScope.launch(dispatcherIO) {
            comorbidityListResponse.postValue(medicalReviewRepo.getComorbidity())
        }
    }

    fun getComplicationList() {
        viewModelScope.launch(dispatcherIO) {
            complicationListResponse.postValue(medicalReviewRepo.getComplication())
        }
    }

    fun getLifeStyleList() {
        viewModelScope.launch(dispatcherIO) {
            lifeStyleListResponse.postValue(medicalReviewRepo.getLifeStyle())
        }
    }

    fun getConfirmDiagnosisList(gender: ArrayList<String>, type: ArrayList<String>) {
        viewModelScope.launch(dispatcherIO) {
            diagnosisListResponse.postValue(medicalReviewRepo.getDiagnosis(gender, type))
        }
    }

    fun getCurrentMedicationList() {
        viewModelScope.launch(dispatcherIO) {
            currentMedicationResponse.postValue(medicalReviewRepo.getCurrentMedicationList())
        }
    }

    fun getCurrentMedicationList(type: String) {
        viewModelScope.launch(dispatcherIO) {
            currentMedicationResponse.postValue(medicalReviewRepo.getCurrentMedicationList(type))
        }
    }

    fun getPhysicalExaminationEntity() {
        viewModelScope.launch(dispatcherIO) {
            physicalExaminationResponse.postValue(medicalReviewRepo.getPhysicalExaminationList())
        }
    }

    fun createFirstMedicalReview(request: InitialEncounterRequest) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                createFirstMedicalReviewResponse.postLoading()
                try {
                    val response = medicalReviewRepo.createFirstMedicalReview(request)
                    if (response.isSuccessful) {
                        createFirstMedicalReviewResponse.postSuccess(response.body())
                    } else {
                        createFirstMedicalReviewResponse.postError()
                    }
                } catch (e: Exception) {
                    createFirstMedicalReviewResponse.postError()
                }
            }
        } else {
            createFirstMedicalReviewResponse.postError(UIConstants.noInternetMessage)
        }
    }

    fun getComplaints() {
        viewModelScope.launch(dispatcherIO) {
            chiefCompliants.postValue(medicalReviewRepo.getChiefComplaints())
        }
    }

    fun createContinuousMedicalReview(request: MedicalReviewEditModel) {
        if (connectivityManager.isNetworkAvailable()) {
            continuousMedicalReviewResponse.postLoading()
            viewModelScope.launch(dispatcherIO) {
                try {
                    val response = medicalReviewRepo.createContinuousMedicalReview(request)
                    if (response.isSuccessful) {
                        continuousMedicalReviewResponse.postSuccess(response.body())
                    } else {
                        continuousMedicalReviewResponse.postError()
                    }
                } catch (e: Exception) {
                    continuousMedicalReviewResponse.postError()
                }
            }
        } else {
            continuousMedicalReviewResponse.postError(UIConstants.noInternetMessage)
        }
    }

    fun uploadSignature(
        signatureBitmap: Bitmap,
        filePath: File,
        request: MedicalReviewBaseRequest
    ) {
        try {
            viewModelScope.launch(dispatcherIO) {
                postSignatureSuccessResponse.postLoading()
                filePath.mkdirs()
                val signature = "${request.patientVisitId}$SIGN_SUFFIX.jpeg"
                val file = File(filePath, signature)
                if (file.exists()) file.delete()
                try {
                    val out = FileOutputStream(file)
                    signatureBitmap.compress(Bitmap.CompressFormat.JPEG, 20, out)
                    out.flush()
                    out.close()
                    val builder = MultipartBody.Builder()
                    builder.setType(MultipartBody.FORM)
                    builder.addFormDataPart(
                        "uri",
                        file.name,
                        file.asRequestBody("multipart/form-data".toMediaTypeOrNull())
                    )
                    val dataRequest = Gson().toJson(request)
                    builder.addFormDataPart("data", dataRequest)
                    val requestBody = builder.build()
                    val token =
                        SecuredPreference.getString(SecuredPreference.EnvironmentKey.TOKEN.toString())
                            ?: ""
                    val response = medicalReviewRepo.postMedicalReviewSignature(token, requestBody)
                    if (response.isSuccessful) {
                        postSignatureSuccessResponse.postSuccess(response.body())
                    } else {
                        postSignatureSuccessResponse.postError()
                    }
                } catch (e: Exception) {
                    postSignatureSuccessResponse.postError()
                }
            }
        } catch (e: Exception) {
            postSignatureSuccessResponse.postError()
        }
    }

    fun getBadgeCount() {
        viewModelScope.launch(dispatcherIO) {
            badgeCountResponse.postLoading()
            try {
                val response = medicalReviewRepo.getBadgeCount(
                    BadgeModel(
                        patientTrackId,
                        SecuredPreference.getSelectedSiteEntity()?.tenantId
                    )
                )
                if (response.isSuccessful) {
                    response.body().let { list ->
                        badgeCountResponse.postSuccess(list)
                    }
                } else
                    badgeCountResponse.postError()
            } catch (e: Exception) {
                badgeCountResponse.postError()
            }
        }
    }
}