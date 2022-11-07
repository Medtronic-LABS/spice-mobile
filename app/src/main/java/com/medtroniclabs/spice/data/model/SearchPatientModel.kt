package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName

data class SearchPatientModel(
    var skip: Int,
    var limit: Int,
    @SerializedName("search_id")
    val searchId: String,
    @SerializedName("is_search_user_org_patient")
    val isSearchUserOrgPatient: Boolean = false,
    @SerializedName("operating_unit")
    val operatingUnit: String?,
    var filter: FilterModel? = null,
    var sort: HashMap<String, Any>? = null,
    @SerializedName("is_labtest_referred")
    var isLabtestReferred : Boolean? = null,
    @SerializedName("is_medication_prescribed")
    var isMedicationPrescribed : Boolean? = null,
)