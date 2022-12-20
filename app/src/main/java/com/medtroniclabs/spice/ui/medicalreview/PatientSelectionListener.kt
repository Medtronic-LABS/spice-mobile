package com.medtroniclabs.spice.ui.medicalreview

import com.medtroniclabs.spice.data.model.PatientListRespModel

interface PatientSelectionListener {
    fun onSelectedPatient(item: PatientListRespModel)
}