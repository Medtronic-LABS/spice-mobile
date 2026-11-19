package org.medtroniclabs.uhis.model

import androidx.room.ColumnInfo
import org.medtroniclabs.uhis.mappingkey.MemberRegistration

/**
 * Lightweight member fields used when building Assessment Tools clinical-workflow tiles
 * (age from DOB, gender matching, and marital status for Family Planning).
 */
data class MemberClinicalProfileModel(
    val gender: String,
    @ColumnInfo("date_of_birth")
    val dateOfBirth: String,
    @ColumnInfo("marital_status")
    val maritalStatus: String? = null,
) {
    /**
     * True when [maritalStatus] exactly matches the stored Married option id (`married`).
     * Same rule as Services Family Planning SQL (`marital_status = 'married'`).
     * Null, single, unmarried, and display-case values like `Married` all return false.
     */
    fun isMarriedForFamilyPlanning(): Boolean = maritalStatus == MemberRegistration.MaritalStatus.MARRIED.value
}
