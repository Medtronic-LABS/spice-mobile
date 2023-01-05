package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class LabTestModel(
    var testName: String? = null,
    var referredBy: Any? = null,
    var referredByDisplay: String? = null,
    var comment: String? = null,
    @SerializedName("result_comments")
    var resultComments: String? = null,
    var isReviewed: Boolean? = false,
    @SerializedName("patient_labtest_results")
    var patientLabtestResults: ArrayList<HashMap<String, Any>>? = null,
    var labTestId: Long? = null,
    var labTestName: String? = null,
    var referredDate: String? = null,
    @SerializedName("result_date")
    var resultDate: String? = null,
    @SerializedName("id")
    val _id: Long? = null,
    @SerializedName("result_update_by")
    var resultUpdateBy: HashMap<String, String>? = null,
    var patientVisitId: Long? = null,
    var resultDetails: ArrayList<Map<String, Any>>? = null,
    var referDateDisplay : String? =null,
    var isAbnormal: Boolean? = false
) : Serializable
