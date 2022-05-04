package com.medtroniclabs.spice.ui.screening.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medtroniclabs.spice.common.ViewUtil
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(private val screeningRepository: ScreeningRepository) :
    ViewModel() {

    val screenedPatientCount = MutableLiveData<Long>()
    val referredPatientCount = MutableLiveData<Long>()
    var isStatsFromSummary: Boolean = false

    init {
        getScreenedPatientCount()
    }

    private fun getScreenedPatientCount() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = screeningRepository.getScreenedPatientCount(
                ViewUtil.getStartDate(),
                ViewUtil.getEndDate(),
                SecuredPreference.getUserId()
            )
            screenedPatientCount.postValue(count)
            getScreenedPatientReferredCount(true)
        }
    }

    private suspend fun getScreenedPatientReferredCount(isReferred: Boolean) {
        val count = screeningRepository.getScreenedPatientReferredCount(
            ViewUtil.getStartDate(),
            ViewUtil.getEndDate(),
            SecuredPreference.getUserId(),
            isReferred
        )
        referredPatientCount.postValue(count)
    }

}