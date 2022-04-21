package com.mdtlabs.ncd.ui.medicalreview.labTechnician

import com.mdtlabs.ncd.data.model.LabTestModel

interface LabResultInterface{
    fun selectedLabResult(result: LabTestModel)
}