package com.mdtlabs.ncd.ui.screening.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.common.ViewUtil
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StatsViewModel @Inject constructor(private val screeningRepository: ScreeningRepository) :
    ViewModel() {

    val screenedPatientCount = MutableLiveData<Long>()
    var isStatsFromSummary: Boolean = false

    init {
        getScreenedPatientCount()
    }

    private fun getScreenedPatientCount() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = screeningRepository.getScreenedPatientCount(ViewUtil.getStartDate(),ViewUtil.getEndDate(),SecuredPreference.getUserId())
            screenedPatientCount.postValue(count)
        }
    }

}