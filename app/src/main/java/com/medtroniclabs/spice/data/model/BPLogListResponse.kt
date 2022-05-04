package com.medtroniclabs.spice.data.model

import java.io.Serializable

data class BPLogListResponse(
    var skip: Int,
    var limit: Int,
    var total: Int,
    var data: ArrayList<BPResponse>?,
    var lastest_bplog: BPResponse?,
    var bp_threshold: BPThreshold? = null
): Serializable

data class BPThreshold(
    var systolic: Int,
    var diastolic: Int
) : Serializable