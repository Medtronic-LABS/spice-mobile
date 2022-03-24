package com.mdtlabs.ncd.data.model

data class PatientLifeStyleResponse(
    var items: ArrayList<PatientLifeStyle>?
) {
    data class PatientLifeStyle(
        var comments: String?,
        var lifestyle_answer: String?,
        var lifestyle: String?,
        var lifestyle_type: String?
    )
}