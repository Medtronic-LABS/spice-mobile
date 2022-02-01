package com.mdtlabs.ncd.data.enrollment

data class EnrollmentSummaryResponse(
    val details: LinkedHashMap<String, Any>,
    val treatmentPlan: LinkedHashMap<String, Any>
)