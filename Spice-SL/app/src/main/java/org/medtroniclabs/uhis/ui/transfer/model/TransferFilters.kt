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
