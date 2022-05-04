package com.medtroniclabs.spice.ui.medicalreview.labTechnician

import com.medtroniclabs.spice.data.model.LabTestModel

interface LabResultInterface{
    fun selectedLabResult(result: LabTestModel)
}