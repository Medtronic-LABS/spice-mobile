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
import org.medtroniclabs.uhis.data.model.MedicalReviewBaseRequest
import org.medtroniclabs.uhis.data.registration.MedicalReviewEditModel
import org.medtroniclabs.uhis.data.registration.PrescriptionModel
import org.medtroniclabs.uhis.db.entity.DiagnosisEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.formgeneration.model.FormResponse
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.repo.OnBoardingRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

@HiltViewModel
class MedicalReviewBaseViewModel @Inject constructor(
    private val onBoardingRepo: OnBoardingRepository,
    private val medicalReviewRepo: MedicalReviewRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    @Inject
    lateinit var connectivityManager: ConnectivityManager
    var origin: String? = null
    val diagnosisListResponse = MutableLiveData<List<DiagnosisEntity>>()
    var showContinuousMedicalReview: Boolean = false
    var medicalReViewRequest: MedicalReviewBaseRequest? = null
    val medicalReviewEditModel: MedicalReviewEditModel = MedicalReviewEditModel()
    var patientTrackId: Long = -1
    var diagnosisList = MutableLiveData<List<DiagnosisEntity>>()
    var nextMedicalReviewDate: String? = null

    val selfCareSelection = HashMap<String, Any>()
    var selectedMedication: PrescriptionModel? = null
    var selectedDiagnoses = HashMap<String, Any>()
    var selectedChipMedications = ArrayList<ChipViewItemModel>()
    var formResponseLiveData = MutableLiveData<Resource<FormResponse>>()
    var instructionsList = arrayListOf<String>()
    var initialReview: Boolean = false
    var selectedChipLabTestMedication = ArrayList<ChipViewItemModel>()
    var selectedLabTestMedication: ResLabTestRecommendations? = null
    var confirmDiagnosis: ArrayList<String>? = null
    var list: List<DiagnosisEntity>? = null

    fun getConfirmDiagnosisList(
        gender: ArrayList<String>,
        type: ArrayList<String>,
    ) {
        viewModelScope.launch(dispatcherIO) {
            diagnosisListResponse.postValue(medicalReviewRepo.getDiagnosis(gender, type))
        }
    }

    fun getDiagnosisList() {
        viewModelScope.launch(dispatcherIO) {
            diagnosisList.postValue(medicalReviewRepo.getDiagnosisList())
        }
    }

    fun fetchWorkFlow(formType: String) {
        viewModelScope.launch(dispatcherIO) {
            try {
                formResponseLiveData.postLoading()
                val response = onBoardingRepo.getFormData(formType)
                formResponseLiveData.postSuccess(response.data)
            } catch (e: Exception) {
                formResponseLiveData.postError(e.message)
            }
        }
    }
}
