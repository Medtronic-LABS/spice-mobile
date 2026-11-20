package org.medtroniclabs.uhis.ui.patient.viewmodel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.appextensions.setError
import org.medtroniclabs.uhis.common.CVDRiskCalculator
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.ncd.BPLogList
import org.medtroniclabs.uhis.data.registration.PatientDetailsModel
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.model.PatientDetailRequest
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

/**
 * A patient is from another upazila when their union is not one of the Nurse's own upazila's.
 * A union missing from the local table counts as another upazila; no union keeps edit available.
 */
internal fun isFromOtherUpazila(
    patientUnionId: Long?,
    patientUnion: VillageEntity?,
    ownUpazilaId: Long,
): Boolean = patientUnionId != null && patientUnion?.chiefdomId != ownUpazilaId

@HiltViewModel
class NurseBioDataViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    @Inject
    lateinit var connectivityManager: ConnectivityManager

    val patientDetailsResponse = MutableLiveData<Resource<PatientDetailsModel>>()
    var isSummary: Boolean = false

    /**
     * True when the patient belongs to an upazila other than the Nurse's own; bio-data edit is
     * hidden for them, because patient edit's Union list holds only the Nurse's own unions.
     */
    val isOtherUpazilaPatient = MutableLiveData<Boolean>()

    /**
     * Resolves the patient's upazila from their union ([patientUnionId]) in the local village table.
     */
    fun checkPatientUpazila(patientUnionId: Long?) {
        viewModelScope.launch(dispatcherIO) {
            val union = patientUnionId?.let { medicalReviewRepo.getVillageById(it) }
            val ownUpazilaId = SecuredPreference.getLong(SecuredPreference.EnvironmentKey.DEFAULT_CHIEFDOM_ID_FOR_NURSE.name)
            isOtherUpazilaPatient.postValue(isFromOtherUpazila(patientUnionId, union, ownUpazilaId))
        }
    }

    // Holds the locally computed CVD risk used when the backend payload doesn't carry a score.
    val cvdRiskResult = MutableLiveData<CVDRiskCalculator.CVDRiskResult>()
    private var cvdRiskComputed = false

    fun getPatientDetails(
        context: Context,
        patientId: String,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            viewModelScope.launch(dispatcherIO) {
                patientDetailsResponse.postLoading()
                try {
                    val response = medicalReviewRepo.getPatientDetails(PatientDetailRequest(patientId = patientId))
                    if (response.isSuccessful) {
                        val res = response.body()
                        if (res?.status == true) {
                            patientDetailsResponse.postSuccess(res.entity)
                        } else {
                            patientDetailsResponse.postError()
                        }
                    } else {
                        patientDetailsResponse.postError()
                    }
                } catch (_: Exception) {
                    patientDetailsResponse.postError()
                }
            }
        } else {
            patientDetailsResponse.setError(context.getString(R.string.no_internet_error))
        }
    }

    /**
     * Computes the CVD risk on the device when the backend doesn't return a pre-computed score.
     * Systolic BP is the average across all readings in the patient's bplog list; the remaining
     * inputs (age, gender, bmi, smoker status) come from the patient details payload, and the
     * risk classification table is read from local storage.
     */
    fun computeCvdRiskIfNeeded(
        details: PatientDetailsModel,
        bpHistory: List<BPLogList>,
    ) {
        if (cvdRiskComputed || details.cvdRiskScore != null) return
        val systolicReadings = bpHistory.mapNotNull { it.avgSystolic }
        if (systolicReadings.isEmpty()) return
        val avgSystolic = systolicReadings.average().toInt()
        cvdRiskComputed = true
        viewModelScope.launch(dispatcherIO) {
            try {
                val riskList = medicalReviewRepo.loadRiskClassificationModels()
                if (riskList.isEmpty()) {
                    cvdRiskComputed = false
                    return@launch
                }
                CVDRiskCalculator
                    .calculateCVDRiskScore(
                        list = riskList,
                        age = details.age,
                        gender = details.gender,
                        bmiValue = details.bmi,
                        avgSystolic = avgSystolic,
                        isSmoker = details.isRegularSmoker == true,
                    )?.let { cvdRiskResult.postValue(it) }
            } catch (_: Exception) {
                cvdRiskComputed = false
            }
        }
    }
}
