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
import com.medtroniclabs.spice.di.IoDispatcher
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams.TYPE_REFILL
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.medicalreview.repo.MedicalReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PrescriptionRefillViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @IoDispatcher private val dispatcherIO: CoroutineDispatcher
) : ViewModel() {

    var patient_track_id: Long? = null
    var patient_visit_id: Long? = null
    var last_refill_visit_id: String? = null
    var tenant_id:Long? = null

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    val patientRefillMedicationList =
        MutableLiveData<Resource<ArrayList<FillPrescriptionListResponse>>>()

    val fillPrescriptionUpdateRequest = MutableLiveData<Resource<HashMap<String, Any>>>()

    val shortageReasonList = MutableLiveData<Resource<List<ShortageReasonEntity>>>()

    val patientRefillHistoryList = MutableLiveData<Resource<ArrayList<PrescriptionRefillHistoryResponse>>>()

    fun getPatientRefillMedicationList(request: FillPrescriptionRequest) {
        viewModelScope.launch(dispatcherIO) {
            try {
                patientRefillMedicationList.postLoading()
                val response = medicalReviewRepo.getPatientFillPrescriptionList(request)
                if (response.isSuccessful) {
                    val res = response.body()
                    if (res?.status == true)
                        patientRefillMedicationList.postSuccess(res.entityList ?: ArrayList())
                    else
                        patientRefillMedicationList.postError()
                } else {
                    patientRefillMedicationList.postError()
                }
            } catch (e: Exception) {
                patientRefillMedicationList.postError()
            }
        }
    }

    fun fillPrescriptionUpdate(
        patientTrackId: Long,
        tenantId: Long,
        patientVisitId: Long,
        prescriptions: ArrayList<FillPrescription>
    ) {
        viewModelScope.launch(dispatcherIO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    val request = FillPrescriptionUpdateRequest(
                        patientTrackId,
                        tenantId,
                        patientVisitId,
                        prescriptions
                    )
                    fillPrescriptionUpdateRequest.postLoading()
                    val response = medicalReviewRepo.fillPrescriptionUpdate(request)
                    if (response.isSuccessful) {
                        response.body()?.entity?.let {
                            fillPrescriptionUpdateRequest.postSuccess(it)
                        } ?: kotlin.run {
                            fillPrescriptionUpdateRequest.postError()
                        }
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
        patientRefillMedicationList.value?.data?.filter { it.prescriptionFilledDays != 0 }
            ?.forEach { data ->
                data.prescriptionFilledDays?.let { filledDays ->
                    list.add(
                        FillPrescription(
                            data.id,
                            filledDays,
                            data.reason,
                            data.otherReasonDetail,
                            data.instructionModified ?: data.instructionNote,
                            data.instructionUpdated
                        )
                    )
                }
            }
        return list
    }

    fun getShortageReasonList() {
        viewModelScope.launch(dispatcherIO) {
            try {
                shortageReasonList.postLoading()
                shortageReasonList.postSuccess(medicalReviewRepo.getShortageReasonList(TYPE_REFILL))
            } catch (e: Exception) {
                shortageReasonList.postError()
            }
        }
    }

    fun getPrescriptionRefillHistory(request: PatientPrescriptionModel){
        viewModelScope.launch(dispatcherIO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    patientRefillHistoryList.postLoading()
                    val response = medicalReviewRepo.getPrescriptionRefillHistory(request)
                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true)
                            patientRefillHistoryList.postSuccess(res.entityList ?: ArrayList())
                        else
                            patientRefillHistoryList.postError()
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