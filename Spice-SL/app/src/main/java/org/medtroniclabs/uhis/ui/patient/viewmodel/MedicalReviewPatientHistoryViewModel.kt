package org.medtroniclabs.uhis.ui.patient.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.data.medicalreview.ResLabTestRecommendations
import org.medtroniclabs.uhis.data.model.ChipViewItemModel
import org.medtroniclabs.uhis.data.registration.InvestigationReq
import org.medtroniclabs.uhis.data.registration.LabTestListResponse
import org.medtroniclabs.uhis.data.registration.PatientHistoryRequest
import org.medtroniclabs.uhis.data.registration.PatientLabTestHistoryResponse
import org.medtroniclabs.uhis.data.registration.PatientPrescriptionHistoryResponse
import org.medtroniclabs.uhis.data.registration.PrescriptionModel
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.model.LabTestListRequest
import org.medtroniclabs.uhis.model.ReferralDetailRequest
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class MedicalReviewPatientHistoryViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    var origin: String? = null
    val patientLabTestHistoryResponse =
        MutableLiveData<Resource<PatientLabTestHistoryResponse>>()

    val patientLabTestHistoryResponseByID =
        MutableLiveData<Resource<PatientLabTestHistoryResponse>>()

    var selectedPatientId: Long? = null

    var selectedPatientPrescription: Long? = null

    val patientPrescriptionHistoryResponse =
        MutableLiveData<Resource<PatientPrescriptionHistoryResponse>>()

    val patientPrescriptionHistoryResponseBYID =
        MutableLiveData<Resource<PatientPrescriptionHistoryResponse>>()

    val patientLabTestRecommendation =
        MutableLiveData<Resource<List<ResLabTestRecommendations>>>()
    var investigationUIModel: ArrayList<ResLabTestRecommendations>? = null
    val labTestListResponse = MutableLiveData<Resource<LabTestListResponse>>()
    val labTestListContinousResponse = MutableLiveData<Resource<LabTestListResponse>>()
    var patientTrackId: Long = -1L
    var patientVisitId: Long = -1L
    var patientReference: String? = null

    var chipList = ArrayList<ChipViewItemModel>()
    var chipListLT = ArrayList<ChipViewItemModel>()
    var activityList: MutableList<ChipViewItemModel>? = null
    var prescriptionList: List<PrescriptionModel>? = null

    fun getPatientLabTestHistoryById(request: PatientHistoryRequest) {
        viewModelScope.launch(dispatcherIO) {
            patientLabTestHistoryResponseByID.postLoading()
            try {
                val response = medicalReviewRepo.getPatientLabTestHistory(
                    ReferralDetailRequest(
                        patientReference = patientReference,
                        encounterId = request.patientVisitId?.toString(),
                    ),
                )
                if (response.isSuccessful && response.body()?.status == true) {
                    patientLabTestHistoryResponseByID.postSuccess(
                        NurseFhirMapper.mapLabTestHistory(response.body()?.entity),
                    )
                } else {
                    patientLabTestHistoryResponseByID.postError()
                }
            } catch (_: Exception) {
                patientLabTestHistoryResponseByID.postError()
            }
        }
    }

    fun getPatientPrescriptionHistory(request: PatientHistoryRequest) {
        viewModelScope.launch(dispatcherIO) {
            patientPrescriptionHistoryResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientPrescriptionHistoryList(
                    ReferralDetailRequest(
                        patientReference = patientReference,
                        encounterId = request.patientVisitId?.toString(),
                    ),
                )
                if (response.isSuccessful && response.body()?.status == true) {
                    patientPrescriptionHistoryResponse.postSuccess(
                        NurseFhirMapper.mapPrescriptionHistory(response.body()?.entity),
                    )
                } else {
                    patientPrescriptionHistoryResponse.postError()
                }
            } catch (_: Exception) {
                patientPrescriptionHistoryResponse.postError()
            }
        }
    }

    fun getPatientPrescriptionHistoryById(request: PatientHistoryRequest) {
        viewModelScope.launch(dispatcherIO) {
            patientPrescriptionHistoryResponseBYID.postLoading()
            try {
                val response = medicalReviewRepo.getPatientPrescriptionHistoryList(
                    ReferralDetailRequest(
                        patientReference = patientReference,
                        encounterId = request.patientVisitId?.toString(),
                    ),
                )
                if (response.isSuccessful && response.body()?.status == true) {
                    patientPrescriptionHistoryResponseBYID.postSuccess(
                        NurseFhirMapper.mapPrescriptionHistory(response.body()?.entity),
                    )
                } else {
                    patientPrescriptionHistoryResponseBYID.postError()
                }
            } catch (_: Exception) {
                patientPrescriptionHistoryResponseBYID.postError()
            }
        }
    }

    fun getPatientLabTestRecommendation(countryID: Long) {
        viewModelScope.launch(dispatcherIO) {
            patientLabTestRecommendation.postLoading()
            val request = InvestigationReq(countryID)
            try {
                val response = medicalReviewRepo.getPatientLabTestRecommendation(request)
                if (response.isSuccessful) {
                    val res = response.body()
                    if (res?.status == true) {
                        patientLabTestRecommendation.postSuccess(res.entityList)
                    } else {
                        patientLabTestRecommendation.postError()
                    }
                } else {
                    patientLabTestRecommendation.postError()
                }
            } catch (_: Exception) {
                patientLabTestRecommendation.postError()
            }
        }
    }

    fun getLabTestList() {
        viewModelScope.launch(dispatcherIO) {
            labTestListResponse.postLoading()
            labTestListContinousResponse.postLoading()
            try {
                val response = medicalReviewRepo.getPatientLabTests(
                    LabTestListRequest(patientReference = patientReference ?: ""),
                )
                if (response.isSuccessful && response.body()?.status == true) {
                    labTestListResponse.postSuccess(
                        NurseFhirMapper.mapLabTestList(response.body()?.entityList, resultUpdated = true),
                    )
                    labTestListContinousResponse.postSuccess(
                        NurseFhirMapper.mapLabTestList(response.body()?.entityList, resultUpdated = false),
                    )
                } else {
                    labTestListResponse.postError()
                    labTestListContinousResponse.postError()
                }
            } catch (_: Exception) {
                labTestListResponse.postError()
                labTestListContinousResponse.postError()
            }
        }
    }
}
