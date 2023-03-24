package com.medtroniclabs.spice.ui.medicalreview.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.db.tables.FormEntity
import com.medtroniclabs.spice.di.IoDispatcher
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SDOHViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository,
    @IoDispatcher private val dispatcherIO: CoroutineDispatcher
) :
    ViewModel() {

    var userValues: HashMap<String, Any>? = null
    var formResponseListLiveData = MutableLiveData<Resource<FormEntity>>()

    fun fetchWorkFlow() {
        viewModelScope.launch(dispatcherIO) {
            try {
                formResponseListLiveData.postLoading()
                val formResponse = screeningRepository.getFormBasedOnType(
                    DefinedParams.Workflow,
                    SecuredPreference.getUserId()
                )
                formResponseListLiveData.postSuccess(formResponse)
            } catch (e: Exception) {
                formResponseListLiveData.postError(e.message)
            }
        }
    }
}