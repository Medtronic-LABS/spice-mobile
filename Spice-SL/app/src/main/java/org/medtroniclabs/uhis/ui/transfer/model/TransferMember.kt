package org.medtroniclabs.uhis.ui.transfer.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class TransferService(
    val name: String,
    val date: String,
    val status: String,
)

data class TransferMember(
    val name: String,
    val gender: String,
    val age: Int,
    val village: String,
    val isExternal: Boolean,
    val isHouseholdHead: Boolean,
    val mobile: String,
    val nid: String,
    val householdHead: String,
    val householdName: String = "",
    val registrationDate: String,
    val sk: String,
    val ss: String,
    val totalInHousehold: Int,
    val services: ImmutableList<TransferService>,
    val id: Long = 0,
    val patientId: String = "",
    val householdId: Long = 0,
    val unionId: Long = 0,
    val villageId: Long = 0,
    val shasthyaShebikaId: Long = 0,
    val shasthyaKormiId: Long = 0,
    val householdMemberNames: ImmutableList<String> = persistentListOf(),
)
