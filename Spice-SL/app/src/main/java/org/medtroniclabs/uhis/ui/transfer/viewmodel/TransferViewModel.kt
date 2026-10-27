package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import org.medtroniclabs.uhis.ui.transfer.model.AgeRangeFilter
import org.medtroniclabs.uhis.ui.transfer.model.GenderFilter
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember
import org.medtroniclabs.uhis.ui.transfer.model.TransferMemberCatalog
import javax.inject.Inject

@HiltViewModel
class TransferViewModel @Inject constructor() : ViewModel() {
    val memberGeo = GeoFilterState()

    var genderFilter by mutableStateOf(GenderFilter.ANY)
        private set

    var ageRangeFilter by mutableStateOf(AgeRangeFilter.ANY)
        private set

    var listQuery by mutableStateOf("")
        private set

    var memberResults by mutableStateOf<List<TransferMember>>(emptyList())
        private set

    var selectedMember by mutableStateOf<TransferMember?>(null)
        private set

    val visibleMembers by derivedStateOf {
        val text = listQuery.trim()
        if (text.isEmpty()) {
            memberResults
        } else {
            memberResults.filter { member ->
                member.name.contains(text, ignoreCase = true) ||
                    member.mobile.contains(text, ignoreCase = true) ||
                    member.nid.contains(text, ignoreCase = true)
            }
        }
    }

    fun updateGenderFilter(value: GenderFilter) {
        genderFilter = value
    }

    fun updateAgeRangeFilter(value: AgeRangeFilter) {
        ageRangeFilter = value
    }

    fun updateListQuery(value: String) {
        listQuery = value
    }

    /**
     * Runs the member search for the selected village and clears the in-list filter.
     */
    fun searchMembers() {
        val village = memberGeo.village ?: return
        memberResults = TransferMemberCatalog.search(village, genderFilter, ageRangeFilter)
        listQuery = ""
    }

    fun selectMember(member: TransferMember) {
        selectedMember = member
    }

    fun validateMemberSearch() {
        memberGeo.showErrors = !memberGeo.isComplete
    }
}
