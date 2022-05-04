package com.medtroniclabs.spice.data.model

data class LabTestListResponse(
    var patientLabTest: ArrayList<LabTestModel>? = null,
    var patient_labtest_dates: ArrayList<HashMap<String, Any>>? = null
)