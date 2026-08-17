package org.medtroniclabs.uhis.ui.mypatients.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.model.PatientDetailRequest
import org.medtroniclabs.uhis.model.PatientListRespModel
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.mypatients.repo.PatientRepository
import javax.inject.Inject

/** Patient-detail state retained for the NCD patient-edit flow. */
@HiltViewModel
class PatientDetailViewModel @Inject constructor(
    private val patientRepository: PatientRepository,
    @IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    val patientDetailsLiveData = MutableLiveData<Resource<PatientListRespModel>>()
    var origin: String? = null

    fun getPatients(
        id: String,
        assessmentType: String? = null,
        origin: String? = null,
        patientId: String? = null,
    ) {
        viewModelScope.launch(dispatcherIO) {
            patientDetailsLiveData.postLoading()
            patientDetailsLiveData.postValue(
                patientRepository.getPatients(
                    PatientDetailRequest(
                        patientId = patientId ?: id,
                        assessmentType = assessmentType,
                        id = id,
                        type = origin,
                    ),
                ),
            )
        }
    }

    fun getPatientFHIRId(): String? = patientDetailsLiveData.value?.data?.id

    fun getPatientMemberId(): String? = patientDetailsLiveData.value?.data?.memberId

    fun getPatientId(): String? = patientDetailsLiveData.value?.data?.patientId

    fun getLastRefillVisitId(): String? =
        patientDetailsLiveData.value
            ?.data
            ?.prescribedDetails
            ?.lastRefillVisitId
}
