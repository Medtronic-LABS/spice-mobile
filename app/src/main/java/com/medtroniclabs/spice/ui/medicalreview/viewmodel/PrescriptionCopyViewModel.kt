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
import com.medtroniclabs.spice.db.tables.FrequencyEntity
import com.medtroniclabs.spice.di.IoDispatcher
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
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
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@HiltViewModel
class PrescriptionCopyViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @IoDispatcher private val dispatcherIO: CoroutineDispatcher
    ) :
    ViewModel() {

    val prescriptionListLiveDate = MutableLiveData<Resource<ArrayList<PrescriptionModel>>>()
    val disContinuedPrescriptionListLiveDate =
        MutableLiveData<Resource<ArrayList<PrescriptionModel>>>()
    var patient_track_id: String? = null
    var patient_visit_id: String? = null
    var tenant_id: String? = null
    var prescriptionUIModel: ArrayList<PrescriptionModel>? = null
    val removePrescriptionLiveDate = MutableLiveData<Resource<ResponseDataModel>>()
    var savePrescriptionList: ArrayList<PrescriptionModel>? = null
    val updatePrescriptionLiveDate = MutableLiveData<Resource<ResponseDataModel>>()
    val frequencyList = MutableLiveData<List<FrequencyEntity>>()
    val medicationHistoryLiveData = MutableLiveData<Resource<PatientPrescriptionHistoryResponse>>()
    val reloadInstruction = MutableLiveData<Boolean>()
    val unitList = MutableLiveData<List<UnitMetricEntity>>()

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    fun getPrescriptionList(
        isDiscontinuedMedicationList: Boolean
    ) {
        prescriptionListLiveDate.postLoading()
        viewModelScope.launch(dispatcherIO) {
            try {
                val response = medicalReviewRepo.getPrescriptionList(
                    PatientPrescriptionModel(
                        patientTrackId = patient_track_id,
                        tenantId = tenant_id,
                        isDeleted = isDiscontinuedMedicationList
                    )
                )
                if (response.isSuccessful) {
                    prescriptionListLiveDate.postSuccess(response.body())
                } else {
                    prescriptionListLiveDate.postError()
                }
            } catch (e: Exception) {
                prescriptionListLiveDate.postError()
            }
        }
    }

    fun getDiscountinuedPrescriptionList(
        isDiscontinuedMedicationList: Boolean
    ) {
        disContinuedPrescriptionListLiveDate.postLoading()
        viewModelScope.launch(dispatcherIO) {
            try {
                val response = medicalReviewRepo.getPrescriptionList(
                    PatientPrescriptionModel(
                        patientTrackId = patient_track_id,
                        tenantId = tenant_id,
                        isDeleted = isDiscontinuedMedicationList
                    )
                )
                if (response.isSuccessful) {
                    disContinuedPrescriptionListLiveDate.postSuccess(response.body())
                } else {
                    disContinuedPrescriptionListLiveDate.postError()
                }
            } catch (e: Exception) {
                disContinuedPrescriptionListLiveDate.postError()
            }
        }
    }

    fun removePrescription(prescriptionId: String, discontinuedReason: String?) {
        if (connectivityManager.isNetworkAvailable()) {
            removePrescriptionLiveDate.postLoading()
            viewModelScope.launch(dispatcherIO) {
                try {
                    val response = medicalReviewRepo.removePrescription(
                        PatientPrescriptionModel(
                            _id = prescriptionId,
                            patientVisitId = patient_visit_id,
                            tenantId = tenant_id,
                            discontinuedReason = discontinuedReason,
                            patientTrackId = patient_track_id
                        )
                    )
                    if (response.isSuccessful) {
                        removePrescriptionLiveDate.postSuccess(response.body())
                    } else {
                        removePrescriptionLiveDate.postError()
                    }
                } catch (e: Exception) {
                    removePrescriptionLiveDate.postError()
                }
            }
        } else {
            removePrescriptionLiveDate.postError(UIConstants.noInternetMessage)
        }
    }


    fun createOrUpdatePrescription(
        signatureBitmap: Bitmap,
        filePath: File,
        request: PatientPrescriptionModel
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            updatePrescriptionLiveDate.postLoading()
            viewModelScope.launch(dispatcherIO) {
                try {
                    filePath.mkdirs()
                    val signature = "${request.patientVisitId}${DefinedParams.SIGN_SUFFIX}.jpeg"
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
                        val response: Response<ResponseDataModel> =
                            medicalReviewRepo.updatePrescription(token, requestBody)
                        if (response.isSuccessful) {
                            updatePrescriptionLiveDate.postSuccess(response.body())
                        } else {
                            updatePrescriptionLiveDate.postError()
                        }
                    } catch (e: Exception) {
                        updatePrescriptionLiveDate.postError()
                    }
                } catch (e: Exception) {
                    updatePrescriptionLiveDate.postError()
                }
            }
        } else {
            updatePrescriptionLiveDate.postError(UIConstants.noInternetMessage)
        }
    }

    fun getFrequencyList() {
        viewModelScope.launch(dispatcherIO) {
            frequencyList.postValue(medicalReviewRepo.getFrequency())
        }
    }

    fun getMedicationHistory(prescriptionId: String) {
        medicationHistoryLiveData.postLoading()
        viewModelScope.launch(dispatcherIO) {
            try {
                val response = medicalReviewRepo.getPatientPrescriptionHistoryList(
                    PatientHistoryRequest(
                        isLatestRequired = false,
                        patientVisitId = null,
                        patientTrackId = "" + patient_track_id,
                        prescriptionId = prescriptionId,
                        tenantId = "" + tenant_id
                    )
                )
                if (response.isSuccessful) {
                    medicationHistoryLiveData.postSuccess(response.body())
                } else {
                    medicationHistoryLiveData.postError()
                }
            } catch (e: Exception) {
                medicationHistoryLiveData.postError()
            }
        }
    }

    fun getDosageUnitList() {
        viewModelScope.launch(dispatcherIO) {
            try {
                unitList.postValue(medicalReviewRepo.getUnitList(DefinedParams.PRESCRIPTION))
            } catch (_: Exception) {
                //Exception - Catch block
            }
        }
    }
}