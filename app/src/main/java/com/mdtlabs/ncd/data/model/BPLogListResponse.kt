package com.mdtlabs.ncd.data.model

data class BPLogListResponse(
    var skip: Int,
    var limit: Int,
    var total: Int,
    var data: ArrayList<BPResponse>?,
    var lastest_bplog: ArrayList<BPResponse>?
)
