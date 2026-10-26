package org.medtroniclabs.uhis.ui.transfer.model

import androidx.annotation.StringRes
import org.medtroniclabs.uhis.R

enum class GenderFilter(
    @StringRes val labelRes: Int,
) {
    ANY(R.string.transfer_any),
    MALE(R.string.male),
    FEMALE(R.string.female),
    OTHER(R.string.gender_other),
}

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
 * Returns whether a member gender satisfies this filter. [ANY] matches every gender.
 */
fun GenderFilter.matches(memberGender: String): Boolean =
    when (this) {
        GenderFilter.ANY -> true
        GenderFilter.MALE -> memberGender.equals("Male", ignoreCase = true)
        GenderFilter.FEMALE -> memberGender.equals("Female", ignoreCase = true)
        GenderFilter.OTHER -> memberGender.equals("Other", ignoreCase = true)
    }

/**
 * Returns whether an age in years falls in this range. [AgeRangeFilter.SENIOR] starts above 60.
 */
fun AgeRangeFilter.matches(age: Int): Boolean =
    when (this) {
        AgeRangeFilter.ANY -> true
        AgeRangeFilter.CHILD -> age <= 18
        AgeRangeFilter.YOUNG_ADULT -> age in 19..35
        AgeRangeFilter.ADULT -> age in 36..60
        AgeRangeFilter.SENIOR -> age > 60
    }
