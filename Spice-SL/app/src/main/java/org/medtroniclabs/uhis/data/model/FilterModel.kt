package org.medtroniclabs.uhis.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

data class FilterModel(
    var origin: String? = null,
    var selectedTab: String? = null,
    // filterTypeA
    var patientStatus: String? = null,
    var riskStatus: String? = null,
    var villageId: Long? = null,
    var cvdRisk: String? = null,
    var diagnosisType: String? = null,
    var isDefaultPcFilter: Boolean = true,
    var registrationDate: String? = null,
    var healthCondition: String? = null,
    var customRegistrationDate: CustomDate? = null,
    // filterTypeC
    var referralReason: String? = null,
    var dateRange: String? = null,
    var customOption: Boolean? = null,
    var customDate: CustomDate? = null,
    var subVillageId: Long? = null,
    var referredSite: String? = null,
    var remainingAttempts: List<Int>? = null,
    var callStatus: String? = null,
    var daysSinceLastCall: String? = null,
    var patientType: String? = null,
    var divisionId: Long? = null,
    var districtId: Long? = null,
    var upazilaIds: List<Long>? = null,
)

@Parcelize
data class PatientFilterByDivisionDistrictUpazila(
    val divisionId: Long? = null,
    val districtId: Long? = null,
    val upazilaIds: List<Long>? = null,
) : Parcelable

class CustomDate(var startDate: String? = null, var endDate: String? = null)
