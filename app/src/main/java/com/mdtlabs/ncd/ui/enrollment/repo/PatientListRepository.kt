package com.mdtlabs.ncd.ui.enrollment.repo

import com.mdtlabs.ncd.network.ApiHelper
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.enrollment.model.PatientModel
import javax.inject.Inject

class PatientListRepository @Inject constructor(
    private var apiHelper: ApiHelper
) {
    fun getPatients() = patientList

    private val patientList = arrayListOf(
        PatientModel(123, "Satheesh", 28, 0, ""),
        PatientModel(234, "Ragu", 23, 0, ""),
        PatientModel(743, "Ashok", 31, 0, ""),
        PatientModel(944, "Rani", 42, 1, ""),
        PatientModel(277, "Karthick", 18, 0, "")
    )
}