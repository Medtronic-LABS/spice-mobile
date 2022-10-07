package com.medtroniclabs.spice.ui.medicalreview

import com.medtroniclabs.spice.data.model.SearchResponse

interface PatientSelectionListener {
    fun onSelectedPatient(item: SearchResponse)
}