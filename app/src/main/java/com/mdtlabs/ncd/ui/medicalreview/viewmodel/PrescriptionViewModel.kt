package com.mdtlabs.ncd.ui.medicalreview.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.*
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@HiltViewModel
class PrescriptionViewModel @Inject constructor(private val medicalReviewRepo: MedicalReviewRepository) :
    ViewModel() {

    var patient_track_id: String? = null
    var patient_visit_id: String? = null
    var tenant_id: String? = null

    val createPrescriptionLiveDate = MutableLiveData<Resource<ResponseDataModel>>()
    val updatePrescriptionLiveDate = MutableLiveData<Resource<ResponseDataModel>>()
    val prescriptionListLiveDate = MutableLiveData<Resource<ArrayList<PrescriptionModel>>>()
    val discontinuedMedicationListLiveDate =
        MutableLiveData<Resource<ArrayList<PrescriptionModel>>>()
    val removePrescriptionLiveDate = MutableLiveData<Resource<ResponseDataModel>>()
    val medicationHistoryLiveData = MutableLiveData<Resource<PatientPrescriptionHistoryResponse>>()

    fun createOrUpdatePrescription(
        signatureBitmap: Bitmap,
        filePath: File,
        request: PatientPrescriptionModel,
        liveData: MutableLiveData<Resource<ResponseDataModel>>,
        isUpdate: Boolean
    ) {
        try {
            viewModelScope.launch(Dispatchers.IO) {
                liveData.postLoading()
                filePath.mkdirs()
                val signature = "${request.patient_visit_id}${DefinedParams.SIGN_SUFFIX}.jpeg"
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
                    val response: Response<ResponseDataModel>
                    if (isUpdate)
                        response = medicalReviewRepo.updatePrescription(token, requestBody)
                    else
                        response = medicalReviewRepo.createPrescription(token, requestBody)
                    if (response.isSuccessful) {
                        liveData.postSuccess(response.body())
                    } else {
                        liveData.postError()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    liveData.postError()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            liveData.postError()
        }
    }

    fun getPrescriptionList(
        isDiscontinuedMedicationList: Boolean,
        liveData: MutableLiveData<Resource<ArrayList<PrescriptionModel>>>
    ) {
        try {
            viewModelScope.launch(Dispatchers.IO) {
                liveData.postLoading()
                val response = medicalReviewRepo.getPrescriptionList(
                    PatientPrescriptionModel(
                        patient_track_id = patient_track_id,
                        tenant_id = tenant_id,
                        is_deleted = isDiscontinuedMedicationList
                    )
                )
                if (response.isSuccessful) {
                    liveData.postSuccess(data = response.body())
                } else
                    liveData.postError()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            liveData.postValue(Resource(ResourceState.ERROR))
        }
    }

    fun removePrescription(prescriptionId: String) {
        try {
            viewModelScope.launch(Dispatchers.IO) {
                removePrescriptionLiveDate.postLoading()
                val response = medicalReviewRepo.removePrescription(
                    PatientPrescriptionModel(
                        _id = prescriptionId,
                        patient_visit_id = patient_visit_id,
                        tenant_id = tenant_id
                    )
                )
                if (response.isSuccessful) {
                    removePrescriptionLiveDate.postSuccess(data = response.body())
                } else
                    removePrescriptionLiveDate.postError()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            removePrescriptionLiveDate.postValue(Resource(ResourceState.ERROR))
        }
    }

    fun getMedicationHistory(prescriptionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            medicationHistoryLiveData.postLoading()
            try {
                val response = medicalReviewRepo.getPatientPrescriptionHistoryList(
                    PatientHistoryRequest(
                        is_latest_required = true,
                        patient_visit_id = patient_visit_id,
                        patient_track_id = "" + patient_track_id,
                        prescription_id = prescriptionId,
                        tenant_id = "" + tenant_id
                    )
                )
                if (response.isSuccessful) {
                    medicationHistoryLiveData.postSuccess(response.body())
                } else {
                    medicationHistoryLiveData.postError()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                medicationHistoryLiveData.postError()
            }
        }
    }
}