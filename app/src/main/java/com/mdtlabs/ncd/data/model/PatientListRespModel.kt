package com.mdtlabs.ncd.data.model

data class PatientListRespModel(
    var skip: Int,
    var limit: Int,
    var total: Int,
    var data: ArrayList<SearchResponse>
)