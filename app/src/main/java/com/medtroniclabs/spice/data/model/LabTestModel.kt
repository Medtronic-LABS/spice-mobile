package com.medtroniclabs.spice.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class LabTestModel(
    var testName: String? = null,
    @SerializedName("referred_by")
    var referredBy: Any? = null,
    @SerializedName("referred_by_display")
    var referredByDisplay: String? = null,
    var comment: String? = null,
    @SerializedName("result_comments")
    var resultComments: String? = null,
    @SerializedName("is_reviewed")
    var isReviewed: Boolean? = false,
    @SerializedName("patient_labtest_results")
    var patientLabtestResults: ArrayList<HashMap<String, Any>>? = null,
    @SerializedName("labtest_id")
    var labtestId: String? = null,
    @SerializedName("labtest_name")
    var labtestName: String? = null,
    @SerializedName("referred_date")
    var referredDate: String? = null,
    @SerializedName("result_date")
    var resultDate: String? = null,
    val _id: String? = null,
    @SerializedName("result_update_by")
    var resultUpdateBy: HashMap<String, String>? = null,
    @SerializedName("patient_visit_id")
    var patientVisitId: String? = null,
    var resultDetails: ArrayList<Map<String, Any>>? = null,
    var referDateDisplay : String? =null,
    @SerializedName("is_abnormal")
    var isAbnormal: Boolean? = false
) : Serializable
