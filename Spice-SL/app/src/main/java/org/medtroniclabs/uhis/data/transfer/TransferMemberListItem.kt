package org.medtroniclabs.uhis.data.transfer

/**
 * One member returned by the member-transfer member-list API.
 */
data class TransferMemberListItem(
    val memberId: String? = null,
    val patientId: String? = null,
    val memberName: String? = null,
    val gender: String? = null,
    val dateOfBirth: String? = null,
    val householdId: String? = null,
    val householdHeadName: String? = null,
    val externalMember: Boolean? = null,
    val phoneNumber: String? = null,
    val nationalId: String? = null,
    val unionId: Long? = null,
    val villageId: Long? = null,
    val shasthyaShebikaId: Long? = null,
    val shasthyaShebikaName: String? = null,
    val shasthyaKormiId: Long? = null,
    val shasthyaKormiName: String? = null,
)
