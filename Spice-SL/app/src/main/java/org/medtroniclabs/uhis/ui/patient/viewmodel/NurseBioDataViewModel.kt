package org.medtroniclabs.uhis.ui.patient.viewmodel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.appextensions.setError
import org.medtroniclabs.uhis.common.CVDRiskCalculator
import org.medtroniclabs.uhis.data.registration.PatientDetailsModel
import org.medtroniclabs.uhis.db.entity.RiskClassificationModel
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.model.PatientDetailRequest
import org.medtroniclabs.uhis.ncd.data.BPLogList
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import java.lang.reflect.Type
import javax.inject.Inject

@HiltViewModel
class NurseBioDataViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    @Inject
    lateinit var connectivityManager: ConnectivityManager

    val patientDetailsResponse = MutableLiveData<Resource<PatientDetailsModel>>()
    var isSummary: Boolean = false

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
                val riskList = loadRiskClassificationModels()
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

    private suspend fun loadRiskClassificationModels(): ArrayList<RiskClassificationModel> {
        val riskFactors = medicalReviewRepo.riskFactorListing()
        if (riskFactors.isEmpty()) return arrayListOf()
        val baseType: Type = object : TypeToken<ArrayList<RiskClassificationModel>>() {}.type
        return Gson().fromJson<ArrayList<RiskClassificationModel>>(
            riskFactors[0].nonLabEntity,
            baseType,
        ) ?: arrayListOf()
    }
}
