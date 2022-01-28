package com.mdtlabs.ncd.ui.enrollment.model

data class EnrollmentSummaryResponse(
    val details: LinkedHashMap<String, Any>,
    val treatmentPlan: LinkedHashMap<String, Any>
)