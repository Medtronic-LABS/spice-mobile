package org.medtroniclabs.uhis.ui.transfer.model

import androidx.annotation.StringRes
import kotlinx.serialization.Serializable
import org.medtroniclabs.uhis.R

@Serializable
enum class GenderFilter(
    @StringRes val labelRes: Int,
) {
    ANY(R.string.transfer_any),
    MALE(R.string.male),
    FEMALE(R.string.female),
    OTHER(R.string.gender_other),
}

@Serializable
enum class AgeRangeFilter(
    @StringRes val labelRes: Int,
) {
    ANY(R.string.transfer_any),
    CHILD(R.string.transfer_age_0_18),
    YOUNG_ADULT(R.string.transfer_age_19_35),
    ADULT(R.string.transfer_age_36_60),
    SENIOR(R.string.transfer_age_60_plus),
}

/**
 * Gender sent on the member-list request. Any omits the query.
 */
fun GenderFilter.toApiValue(): String? =
    when (this) {
        GenderFilter.ANY -> null
        GenderFilter.MALE -> "male"
        GenderFilter.FEMALE -> "female"
        GenderFilter.OTHER -> "other"
    }

/**
 * Age range sent on the member-list request. Any omits the query.
 */
fun AgeRangeFilter.toApiValue(): String? =
    when (this) {
        AgeRangeFilter.ANY -> null
        AgeRangeFilter.CHILD -> "0-18"
        AgeRangeFilter.YOUNG_ADULT -> "19-35"
        AgeRangeFilter.ADULT -> "36-60"
        AgeRangeFilter.SENIOR -> "60+"
    }
