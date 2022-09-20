package com.medtroniclabs.spice.data.model

import java.io.Serializable

data class LabTestModel(
    var testName: String? = null,
    var referred_by: Any? = null,
    var referred_by_display: String? = null,
    var comment: String? = null,
    var result_comments: String? = null,
    var is_reviewed: Boolean? = false,
    var patient_labtest_results: ArrayList<HashMap<String, Any>>? = null,
    var labtest_id: String? = null,
    var labtest_name: String? = null,
    var referred_date: String? = null,
    var result_date: String? = null,
    val _id: String? = null,
    var result_update_by: HashMap<String, String>? = null,
    var patient_visit_id: String? = null,
    var resultDetails: ArrayList<Map<String, Any>>? = null,
    var referDateDisplay : String? =null,
    var is_abnormal: Boolean? = false,
    var is_other_lab_test: Boolean? = false
) : Serializable
