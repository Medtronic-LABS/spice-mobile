package com.mdtlabs.ncd.data.model

data class LabTestModel(
    val testName: String? = null,
    val referredOn: String? = null,
    val testedOn: String? = null,
    val value: String? = null,
    val comment: String? = null,
    var canEdit: Boolean? = true,
    var canRemove: Boolean? = true,
    var canDelete: Boolean? = false
)
