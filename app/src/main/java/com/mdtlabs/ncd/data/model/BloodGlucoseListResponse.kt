package com.mdtlabs.ncd.data.model

data class BloodGlucoseListResponse(
    var skip: Int,
    var limit: Int,
    var total: Int,
    var data: ArrayList<BloodGlucose>?,
    var latest_glucoselog: BloodGlucose?
)
