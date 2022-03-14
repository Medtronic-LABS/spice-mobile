package com.mdtlabs.ncd.ui.enrollment.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.mdtlabs.ncd.data.enrollment.LIST_LIMIT
import com.mdtlabs.ncd.data.enrollment.PatientListDataSource
import com.mdtlabs.ncd.network.ApiHelper
import com.mdtlabs.ncd.ui.medicalreview.GetPatientsCount
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PatientListViewModel @Inject constructor(private val apiHelper: ApiHelper) : ViewModel(),
    GetPatientsCount {

    var totalPatientCount = MutableLiveData<String>()

    val patients = Pager(config = PagingConfig(pageSize = LIST_LIMIT), pagingSourceFactory = {
        PatientListDataSource(apiHelper, this)
    }).flow.cachedIn(viewModelScope)

    override fun patientsCount(count: String) {
        totalPatientCount.postValue(count)
    }
}