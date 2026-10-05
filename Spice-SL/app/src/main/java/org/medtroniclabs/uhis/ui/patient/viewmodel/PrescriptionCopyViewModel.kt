package org.medtroniclabs.uhis.ui.patient.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.data.PrescriptionListRequest
import org.medtroniclabs.uhis.data.UpdateMedicationModel
import org.medtroniclabs.uhis.data.registration.PrescriptionModel
import org.medtroniclabs.uhis.db.entity.DosageFrequency
import org.medtroniclabs.uhis.db.entity.UnitMetricEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class PrescriptionCopyViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    val prescriptionListLiveDate = MutableLiveData<Resource<ArrayList<PrescriptionModel>>>()
    var patientTrackId: Long? = null
    var patientVisitId: Long? = null
    var tenantId: Long? = null
    var patientReference: String? = null
    var prescriptionUIModel: ArrayList<PrescriptionModel>? = null
    var savePrescriptionList: ArrayList<UpdateMedicationModel>? = null
    val frequencyList = MutableLiveData<List<DosageFrequency>>()
    val reloadInstruction = MutableLiveData<Boolean>()
    val unitList = MutableLiveData<List<UnitMetricEntity>>()

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    fun getPrescriptionList(isDiscontinuedMedicationList: Boolean) {
        prescriptionListLiveDate.postLoading()
        viewModelScope.launch(dispatcherIO) {
            try {
                val response = medicalReviewRepo.getPrescriptionList(
                    PrescriptionListRequest(
                        patientReference = patientReference,
                        isActive = !isDiscontinuedMedicationList,
                    ),
                )
                if (response.isSuccessful && response.body()?.status == true) {
                    prescriptionListLiveDate.postSuccess(
                        NurseFhirMapper.mapPrescriptionList(response.body()?.entity),
                    )
                } else {
                    prescriptionListLiveDate.postError()
                }
            } catch (_: Exception) {
                prescriptionListLiveDate.postError()
            }
        }
    }

    fun getFrequencyList() {
        viewModelScope.launch(dispatcherIO) {
            frequencyList.postValue(medicalReviewRepo.getDosageFrequencyList())
        }
    }

    fun getDosageUnitList() {
        viewModelScope.launch(dispatcherIO) {
            try {
                unitList.postValue(medicalReviewRepo.getUnitList(DefinedParams.PRESCRIPTION))
            } catch (_: Exception) {
                // Exception - Catch block
            }
        }
    }
}
