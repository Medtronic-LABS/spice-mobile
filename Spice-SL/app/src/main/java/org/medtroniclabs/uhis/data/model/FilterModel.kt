package org.medtroniclabs.uhis.data.model

import org.medtroniclabs.uhis.db.entity.ChiefDomEntity

data class FilterModel(
    var origin: String? = null,
    var selectedTab: String? = null,
    var screeningReferral: Boolean? = null,
    var isFromPcFilter: Boolean? = null,
    // filterTypeA
    var medicalReviewDate: String? = null,
    var isRedRiskPatient: Boolean? = null,
    var patientStatus: String? = null,
    var cvdRiskLevel: String? = null,
    var riskStatus: String? = null,
    var assessmentDate: String? = null,
    var villageId: Long? = null,
    var cvdRisk: String? = null,
    var diagnosisType: String? = null,
    var selectedParaCounselor: SiteRoleResponse? = null,
    var sessionDate: String? = null,
    var paraCounsellingStatus: ArrayList<String>? = null,
    var isDefaultPcFilter: Boolean = true,
    var registrationDate: String? = null,
    var healthCondition: String? = null,
    var customRegistrationOption: Boolean? = null,
    var customRegistrationDate: CustomDate? = null,
    // filterTypeB
    var labTestReferredDate: String? = null,
    var medicationPrescribedDate: String? = null,
    // filterTypeC
    var referralReason: String? = null,
    var dateRange: String? = null,
    var customOption: Boolean? = null,
    var customDate: CustomDate? = null,
    var subVillageId: Long? = null,
    var referredSite: String? = null,
    var remainingAttempts: List<Int>? = null,
    var shasthyaShebikaId: Long? = null,
    var callStatus: String? = null,
    var daysSinceLastCall: String? = null,
    var patientType: String? = null,
    var divisionId: Long? = null,
    var districtId: Long? = null,
    var upazilaIds: List<Long>? = null,
    var allUpazila: List<ChiefDomEntity>? = null,
)

data class PatientFilterByDivisionDistrictUpazila(
    val divisionId: Long? = null,
    val districtId: Long? = null,
    val upazilaIds: List<Long>? = null,
)

class CustomDate(var startDate: String? = null, var endDate: String? = null)

data class LabelValue(
    val label: String,
    var value: String,
)
