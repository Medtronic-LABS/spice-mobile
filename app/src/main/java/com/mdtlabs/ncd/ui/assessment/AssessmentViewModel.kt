package com.mdtlabs.ncd.ui.assessment

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.mdtlabs.ncd.data.ui.BPModel
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AssessmentViewModel @Inject constructor(private val screeningRepository: ScreeningRepository) :
    ViewModel() {
    var list: ArrayList<BPModel>? = null
    var nationalId = MutableLiveData<String?>()
}