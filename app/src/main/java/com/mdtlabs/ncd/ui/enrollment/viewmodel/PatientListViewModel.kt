package com.mdtlabs.ncd.ui.enrollment.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.mdtlabs.ncd.appextensions.postSuccess
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.ui.enrollment.model.PatientModel
import com.mdtlabs.ncd.ui.enrollment.repo.PatientListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PatientListViewModel @Inject constructor(private val patientListRepo: PatientListRepository) :
    ViewModel() {
    var patientListResponse = MutableLiveData<Resource<ArrayList<PatientModel>>>()

    fun getPatientList() {
        patientListResponse.postSuccess(patientListRepo.getPatients())
    }

}