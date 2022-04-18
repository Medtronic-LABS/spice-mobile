package com.mdtlabs.ncd.ui.medicalreview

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
import com.mdtlabs.ncd.db.tables.FrequencyEntity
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
class PrescriptionCopyViewModel @Inject constructor(private val medicalReviewRepo: MedicalReviewRepository) :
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

    fun getPrescriptionList(
        isDiscontinuedMedicationList: Boolean
    ) {
        try {
            viewModelScope.launch(Dispatchers.IO) {
                prescriptionListLiveDate.postLoading()
                val response = medicalReviewRepo.getPrescriptionList(
                    PatientPrescriptionModel(
                        patient_track_id = patient_track_id,
                        tenant_id = tenant_id,
                        is_deleted = isDiscontinuedMedicationList
                    )
                )
                if (response.isSuccessful) {
                    prescriptionListLiveDate.postSuccess(data = response.body())
                } else
                    prescriptionListLiveDate.postError()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            prescriptionListLiveDate.postValue(Resource(ResourceState.ERROR))
        }
    }

    fun getDiscountinuedPrescriptionList(
        isDiscontinuedMedicationList: Boolean
    ) {
        try {
            viewModelScope.launch(Dispatchers.IO) {
                disContinuedPrescriptionListLiveDate.postLoading()
                val response = medicalReviewRepo.getPrescriptionList(
                    PatientPrescriptionModel(
                        patient_track_id = patient_track_id,
                        tenant_id = tenant_id,
                        is_deleted = isDiscontinuedMedicationList
                    )
                )
                if (response.isSuccessful) {
                    disContinuedPrescriptionListLiveDate.postSuccess(data = response.body())
                } else
                    disContinuedPrescriptionListLiveDate.postError()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            disContinuedPrescriptionListLiveDate.postValue(Resource(ResourceState.ERROR))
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


    fun createOrUpdatePrescription(
        signatureBitmap: Bitmap,
        filePath: File,
        request: PatientPrescriptionModel
    ) {
        try {
            viewModelScope.launch(Dispatchers.IO) {
                updatePrescriptionLiveDate.postLoading()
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
                    val response: Response<ResponseDataModel> =
                        medicalReviewRepo.updatePrescription(token, requestBody)
                    if (response.isSuccessful) {
                        updatePrescriptionLiveDate.postSuccess(response.body())
                    } else {
                        updatePrescriptionLiveDate.postError()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    updatePrescriptionLiveDate.postError()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            updatePrescriptionLiveDate.postError()
        }
    }

    fun getFrequencyList() {
        viewModelScope.launch(Dispatchers.IO) {
            frequencyList.postValue(medicalReviewRepo.getFrequency())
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

    fun getDosageUnitList() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                unitList.postValue(medicalReviewRepo.getUnitList(DefinedParams.PRESCRIPTION))
            } catch (e: Exception) {
            }
        }
    }
}