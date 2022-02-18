package com.mdtlabs.ncd.data.model

data class PatientCreateResponse(
    var enrollment: EnrollmentResponse? = EnrollmentResponse(),
    var glucose_log: GlucoseLogResponse? = GlucoseLogResponse(),
    var bp_log: BPLogResponse? = BPLogResponse(),
    var phq4: PHQ4Response? = PHQ4Response()
)