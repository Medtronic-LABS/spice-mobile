package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class BPLogListResponse(
    var skip: Int,
    var limit: Int,
    var total: Int,
    var bpLogList: ArrayList<BPResponse>?,
    @SerializedName("lastest_bplog")
    var lastestBplog: BPResponse?,
    @SerializedName("bp_threshold")
    var bpThreshold: BPThreshold? = null
): Serializable

data class BPThreshold(
    var systolic: Int,
    var diastolic: Int
) : Serializable