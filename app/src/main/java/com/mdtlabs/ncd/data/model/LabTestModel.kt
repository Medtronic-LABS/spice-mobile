package com.mdtlabs.ncd.data.model

data class LabTestModel(
    var testName: String? = null,
    var referredOn: String? = null,
    var referredBy: String? = null,
    var enteredBy: String? = null,
    var testedOn: String? = null,
    var value: String? = null,
    var comment: String? = null,
    var canEdit: Boolean? = true,
    var canRemove: Boolean? = true,
    var canDelete: Boolean? = false,
    var is_reviewed: Boolean? = false,
    var is_referred: Boolean? = false,
    var patient_labtest_results: ArrayList<HashMap<String, Any>>? = null,
    var labtest_id: String? = null
)
