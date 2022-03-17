package com.mdtlabs.ncd.data.model

data class BloodGlucoseListResponse(
    var skip: Int,
    var limit: Int,
    var total: Int,
    var data: ArrayList<BloodGlucose>?,
    var lastest_bplog: ArrayList<BloodGlucose>?
)
