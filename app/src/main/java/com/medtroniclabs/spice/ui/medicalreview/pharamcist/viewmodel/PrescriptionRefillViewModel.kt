package com.medtroniclabs.spice.ui.medicalreview.pharamcist.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.db.tables.ShortageReasonEntity
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams.TYPE_REFILL
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PrescriptionRefillViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository
) : ViewModel() {

    var patient_track_id: String? = null
    var patient_visit_id: String? = null
    var last_refill_visit_id: String? = null
    var tenant_id:String? = null

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    val patientRefillMedicationList =
        MutableLiveData<Resource<ArrayList<FillPrescriptionListResponse>>>()

    val fillPrescriptionUpdateRequest = MutableLiveData<Resource<HashMap<String, Any>>>()

    val shortageReasonList = MutableLiveData<Resource<List<ShortageReasonEntity>>>()

    val patientRefillHistoryList = MutableLiveData<Resource<ArrayList<PrescriptionRefillHistoryResponse>>>()

    fun getPatientRefillMedicationList(request: FillPrescriptionRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                patientRefillMedicationList.postLoading()
                val response = medicalReviewRepo.getPatientFillPrescriptionList(request)
                if (response.isSuccessful) {
                    patientRefillMedicationList.postSuccess(response.body())
                } else {
                    patientRefillMedicationList.postError()
                }
            } catch (e: Exception) {
                patientRefillMedicationList.postError()
            }
        }
    }

    fun fillPrescriptionUpdate(
        patient_track_id: String,
        tenant_id: String,
        patient_visit_id: String,
        fillprescriptions: ArrayList<FillPrescription>
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    val request = FillPrescriptionUpdateRequest(
                        patient_track_id,
                        tenant_id,
                        patient_visit_id,
                        fillprescriptions
                    )
                    fillPrescriptionUpdateRequest.postLoading()
                    val response = medicalReviewRepo.fillPrescriptionUpdate(request)
                    if (response.isSuccessful) {
                        fillPrescriptionUpdateRequest.postSuccess(response.body())
                    } else {
                        fillPrescriptionUpdateRequest.postError(StringConverter.getErrorMessage(response.errorBody()))
                    }
                } else {
                    fillPrescriptionUpdateRequest.postError(UIConstants.noInternetMessage)
                }
            } catch (e: Exception) {
                fillPrescriptionUpdateRequest.postError()
            }

        }
    }

    fun getFillPrescriptionList(): ArrayList<FillPrescription> {
        val list: ArrayList<FillPrescription> = ArrayList()
        patientRefillMedicationList.value?.data?.filter { it.prescription_filled_days != 0 }
            ?.forEach { data ->
                data.prescription_filled_days?.let { filledDays ->
                    list.add(
                        FillPrescription(
                            data._id,
                            data.prescription,
                            filledDays,
                            data.reason,
                            data.other_reason_detail,
                            data.instruction_modified ?: data.instruction_note,
                            data.instruction_updated
                        )
                    )
                }
            }
        return list
    }

    fun getShortageReasonList() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                shortageReasonList.postLoading()
                shortageReasonList.postSuccess(medicalReviewRepo.getShortageReasonList(TYPE_REFILL))
            } catch (e: Exception) {
                shortageReasonList.postError()
            }
        }
    }

    fun getPrescriptionRefillHistory(request: PatientPrescriptionModel){
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    patientRefillHistoryList.postLoading()
                    val response = medicalReviewRepo.getPrescriptionRefillHistory(request)
                    if (response.isSuccessful) {
                        patientRefillHistoryList.postSuccess(response.body())
                    } else {
                        patientRefillHistoryList.postError()
                    }
                }else{
                    patientRefillHistoryList.postError(UIConstants.noInternetMessage)
                }
            }catch (e: Exception){
                patientRefillHistoryList.postError()
            }
        }
    }
}