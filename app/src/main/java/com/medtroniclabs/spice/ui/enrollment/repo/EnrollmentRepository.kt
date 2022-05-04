package com.medtroniclabs.spice.ui.enrollment.repo

import com.medtroniclabs.spice.network.ApiHelper
import com.medtroniclabs.spice.data.enrollment.EnrollmentSummaryResponse
import retrofit2.Response
import javax.inject.Inject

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

        val treatmentPlan = LinkedHashMap<String, Any>()
        treatmentPlan["medical_review_frequency"] = "Every 3 months"
        treatmentPlan["bp_check_frequency"] = "Every 2 weeks"
        treatmentPlan["target_bp"] = "120/80 mmHg"
        treatmentPlan["bg_check_frequency"] = "Every month"
        treatmentPlan["mental_health_check_frequency"] = "Every 6 months"
        treatmentPlan["hba1c_check_frequency"] = "Every month"
        treatmentPlan["diabetic_foot_check_frequency"] = "Every month"
        treatmentPlan["antenatal_frequency"] = "Every year"

        return Response.success(EnrollmentSummaryResponse(detailsList,treatmentPlan))
    }
}