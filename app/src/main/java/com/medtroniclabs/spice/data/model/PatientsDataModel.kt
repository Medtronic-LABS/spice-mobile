package com.medtroniclabs.spice.data.model

data class PatientsDataModel(
    var skip: Int? = null,
    var limit: Int? = null,
    val searchId: String? = null,
    val isSearchUserOrgPatient: Boolean? = null,
    val tenantId: Long? = null,
    val operatingUnitId: Long? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val phoneNumber: String? = null,
    val isLabtestReferred: Boolean? = null,
    val isMedicationPrescribed: Boolean? = null,
    var patientSortDTO: SortModel? = null,
    var patientFilterDTO: FilterModel? = null
)