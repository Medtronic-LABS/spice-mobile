package com.mdtlabs.ncd.ui.medicalreview.pharamcist.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postError
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.data.model.FillPrescription
import com.mdtlabs.ncd.data.model.FillPrescriptionListResponse
import com.mdtlabs.ncd.data.model.FillPrescriptionRequest
import com.mdtlabs.ncd.data.model.FillPrescriptionUpdateRequest
import com.mdtlabs.ncd.db.tables.ShortageReasonEntity
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.TYPE_REFILL
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.medicalreview.repo.MedicalReviewRepository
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

    val patientRefillMedicationList =
        MutableLiveData<Resource<ArrayList<FillPrescriptionListResponse>>>()

    val fillPrescriptionUpdateRequest = MutableLiveData<Resource<HashMap<String, Any>>>()

    val shortageReasonList = MutableLiveData<Resource<List<ShortageReasonEntity>>>()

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
                e.printStackTrace()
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
            } catch (e: Exception) {
                fillPrescriptionUpdateRequest.postError()
            }

        }
    }

    fun getFillPrescriptionList(): ArrayList<FillPrescription> {
        val list: ArrayList<FillPrescription> = ArrayList()
        patientRefillMedicationList.value?.data?.filter { (it.Instruction_updated || (it.prescription_filled_days != 0)) }
            ?.forEach { data ->
                data.prescription_filled_days?.let { filledDays ->
                    list.add(
                        FillPrescription(
                            data._id,
                            data.prescription,
                            filledDays,
                            data.reason,
                            data.other_reason_detail,
                            data.instruction_note,
                            data.Instruction_updated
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

}