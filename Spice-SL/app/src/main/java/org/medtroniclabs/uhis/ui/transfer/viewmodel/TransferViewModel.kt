package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import org.medtroniclabs.uhis.ui.transfer.model.AgeRangeFilter
import org.medtroniclabs.uhis.ui.transfer.model.GenderFilter
import javax.inject.Inject

@HiltViewModel
class TransferViewModel @Inject constructor() : ViewModel() {
    val memberGeo = GeoFilterState()

    var genderFilter by mutableStateOf(GenderFilter.ANY)
        private set

    var ageRangeFilter by mutableStateOf(AgeRangeFilter.ANY)
        private set

    fun updateGenderFilter(value: GenderFilter) {
        genderFilter = value
    }

    fun updateAgeRangeFilter(value: AgeRangeFilter) {
        ageRangeFilter = value
    }

    fun validateMemberSearch() {
        memberGeo.showErrors = !memberGeo.isComplete
    }
}
