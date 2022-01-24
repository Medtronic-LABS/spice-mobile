package com.mdtlabs.ncd.ui.enrollment.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mdtlabs.ncd.appextensions.postLoading
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.enrollment.model.EnrollmentSummaryResponse
import com.mdtlabs.ncd.ui.enrollment.repo.EnrollmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EnrollmentSummaryViewModel @Inject constructor(private val enrollmentRepository: EnrollmentRepository) :
    ViewModel() {

    var enrollmentSummaryLiveData = MutableLiveData<Resource<EnrollmentSummaryResponse>>()

    fun getEnrollmentSummary() {
        viewModelScope.launch(Dispatchers.IO) {
            enrollmentSummaryLiveData.postLoading()
            try {
                val response = enrollmentRepository.getEnrollmentSummaryDetails()
                if (response.isSuccessful) {
                    val enrollmentSummary = Resource(ResourceState.SUCCESS, response.body())
                    enrollmentSummaryLiveData.postValue(enrollmentSummary)
                } else {
                    enrollmentSummaryLiveData.postValue(Resource(ResourceState.ERROR))
                }
            } catch (e: Exception) {
                enrollmentSummaryLiveData.postValue(Resource(ResourceState.ERROR))
            }
        }
    }
}