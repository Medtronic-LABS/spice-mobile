package org.medtroniclabs.uhis.ui.patient.viewmodel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.convertToUtcDateTime
import org.medtroniclabs.uhis.appextensions.postError
import org.medtroniclabs.uhis.appextensions.postLoading
import org.medtroniclabs.uhis.appextensions.postSuccess
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto
import org.medtroniclabs.uhis.data.registration.UpdatePrescribedFacilityRequest
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class PatientTypeViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val isNonProd: Boolean,
) : BaseViewModel(dispatcherIO) {
    var patientTypeMap = MutableLiveData<Resource<Boolean>>()

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    /**
     * A flag to mutate the prescribed-facility update date based on given magnitude
     */
    var prescribedFacilityDaysMagnitude = 0

    fun isNonProdEnv() = isNonProd

    fun updatePrescribedFacility(
        context: Context,
        request: UpdatePrescribedFacilityRequest,
    ) {
        viewModelScope.launch(dispatcherIO) {
            try {
                if (connectivityManager.isNetworkAvailable()) {
                    patientTypeMap.postLoading()
                    if (isNonProdEnv()) {
                        request.provenance = ProvenanceDto(
                            modifiedDate = (
                                System.currentTimeMillis() + TimeUnit.DAYS.toMillis(
                                    prescribedFacilityDaysMagnitude.toLong(),
                                )
                            ).convertToUtcDateTime(),
                        )
                    }
                    val response = medicalReviewRepo.updatePrescribedFacility(request)
                    if (response.isSuccessful) {
                        val body = response.body()
                        if (body?.status == true) {
                            patientTypeMap.postSuccess()
                        } else {
                            patientTypeMap.postError(body?.message)
                        }
                    } else {
                        patientTypeMap.postError(
                            StringConverter.getErrorMessage(
                                response.errorBody(),
                            ),
                        )
                    }
                } else {
                    patientTypeMap.postError(context.getString(R.string.no_internet_error))
                }
            } catch (e: Exception) {
                patientTypeMap.postError()
            }
        }
    }
}
