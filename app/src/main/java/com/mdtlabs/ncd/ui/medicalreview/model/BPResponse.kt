package com.mdtlabs.ncd.ui.medicalreview.model

data class BPResponse(
    val assessmentDate: String,
    val averageBP: String,
    val pulse: String? = null
)