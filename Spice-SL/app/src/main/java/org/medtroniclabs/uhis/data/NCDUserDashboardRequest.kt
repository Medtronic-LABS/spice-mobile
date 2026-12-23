package org.medtroniclabs.uhis.data

data class NCDUserDashboardRequest(
    val sortField: String? = null,
    val customDate: CustomDateModel? = null,
    val userId: String? = null,
    val filterBySs: List<Long>? = null,
    val filterBySubVillages: List<Long>? = null,
    /**
     * `1` = match encounter SS first, then SS villages vs member village (PO/FO).
     * `0` = match SS villages vs member village only.
     * Set by the dashboard ViewModel.
     */
    val useEncounterSsFilter: Int = 0,
    /**
     * `1` = compute NCD-360-only KPIs (NCD Screening, NCD Follow-up Assessment, Linked to Care).
     * `0` = skip those queries for a Non-NCD 360 facility, where the KPIs are hidden.
     * Set by the dashboard ViewModel.
     */
    val includeNcd360Kpis: Int = 1,
)

data class CustomDateModel(val startDate: String? = null, val endDate: String? = null)

data class NCDUserDashboardResponse(
    val screened: Int,
    val assessed: Int,
    val registered: Int,
    val referred: Int,
    val dispensed: Int,
    val investigated: Int,
    val nutritionistLifestyleCount: Int,
    val psychologicalNotesCount: Int,
    val familyPlanningCount: Int,
    val pregnantWomenRegistrationCount: Int,
    val pregnancyOutcomeCount: Int,
    val ancCount: Int,
    val childVisitCount: Int,
    val tbAssessmentCount: Int,
    val tbContactTracingCount: Int,
    val eyeCareCount: Int,
    val cataractCount: Int,
    val householdRegisteredCount: Int,
    val pwIdentifiedFirst4MonthsWithAncCount: Int,
    val anc3PlusCount: Int,
    val highRiskPregnantWomenCount: Int,
    val totalNcdServicesCount: Int = 0,
    val ncdScreeningFirstServiceCount: Int = 0,
    val ncdFollowUpAssessmentCount: Int = 0,
    val ncdFollowUpReferralCount: Int = 0,
    val linkedToCareCount: Int = 0,
    val glassesSoldCustomStatusCount: Int = 0,
    val ncdEyeScreeningCount: Int = 0,
    val presbyopiaNcdCount: Int = 0,
    val presbyopiaEyeCareCount: Int = 0,
    val presbyopiaCataractCount: Int = 0,
    val cataractIdentifiedCount: Int = 0,
    val ncdServicesInCataractCampCount: Int = 0,
    val patientsReferredForOperationCount: Int = 0,
    val otherServicesCount: Int = 0,
    val memberRegisteredCount: Int = 0,
    val pncWithin72HoursCount: Int = 0,
    val pncAfter72HoursCount: Int = 0,
    val teleTotalCalls: Int = 0,
    val teleSuccessfulCalls: Int = 0,
    val teleUnsuccessfulCalls: Int = 0,
    val teleAvgSuccessfulCallMinutes: Double? = null,
    val teleL2cCount: Int = 0,
)
