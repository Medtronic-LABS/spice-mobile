package com.mdtlabs.ncd.ui.enrollment.repo

import com.mdtlabs.ncd.network.ApiHelper
import com.mdtlabs.ncd.ui.enrollment.model.EnrollmentSummaryResponse
import retrofit2.Response
import javax.inject.Inject
import kotlin.collections.HashMap

class EnrollmentRepository @Inject constructor(private var apiHelper: ApiHelper) {

    suspend fun getEnrollmentSummaryDetails() = tempData()

    private fun tempData(): Response<EnrollmentSummaryResponse> {
        val detailsList = LinkedHashMap<String,Any>()
        detailsList["date_of_enrollment"] = "25 / 01 / 1993"
        detailsList["name"] = "Satheesh"
        detailsList["gender"] = "Male"
        detailsList["age"] = "28"
        detailsList["diagnosis"] = "HTN, DMT1"
        detailsList["cvd_risk_level"] = "32 - High Risk"
        detailsList["average_bp"] = "120/80 mmHg"

        return Response.success(EnrollmentSummaryResponse(detailsList))
    }
}