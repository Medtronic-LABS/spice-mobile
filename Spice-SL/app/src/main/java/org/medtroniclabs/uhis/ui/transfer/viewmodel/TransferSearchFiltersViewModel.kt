package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.transfer.model.AgeRangeFilter
import org.medtroniclabs.uhis.ui.transfer.model.GenderFilter
import org.medtroniclabs.uhis.ui.transfer.model.TransferMember
import org.medtroniclabs.uhis.ui.transfer.model.TransferMemberCatalog
import javax.inject.Inject

/**
 * Location filters for member and household search.
 * Gender, age, and the member results are used only by the member flow.
 */
@HiltViewModel
class TransferSearchFiltersViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    val geo = GeoFilterState(viewModelScope + dispatcherIO)

    private val genderFilterState = MutableStateFlow(GenderFilter.ANY)
    val genderFilter: StateFlow<GenderFilter> = genderFilterState.asStateFlow()

    private val ageRangeFilterState = MutableStateFlow(AgeRangeFilter.ANY)
    val ageRangeFilter: StateFlow<AgeRangeFilter> = ageRangeFilterState.asStateFlow()

    private val memberResultsState = MutableStateFlow<List<TransferMember>>(emptyList())
    val memberResults: StateFlow<List<TransferMember>> = memberResultsState.asStateFlow()

    /**
     * Stores the gender chosen in the optional filters.
     */
    fun updateGenderFilter(value: GenderFilter) {
        genderFilterState.value = value
    }

    /**
     * Stores the age range chosen in the optional filters.
     */
    fun updateAgeRangeFilter(value: AgeRangeFilter) {
        ageRangeFilterState.value = value
    }

    /**
     * Runs the member search for the selected village.
     */
    suspend fun searchMembers() {
        withContext(dispatcherIO) {
            val village = geo.village.value ?: return@withContext
            memberResultsState.value =
                TransferMemberCatalog.search(
                    village,
                    genderFilterState.value,
                    ageRangeFilterState.value,
                )
        }
    }

    /**
     * Marks the location dropdowns when Search is tapped before a village is chosen.
     */
    fun validateSearch() {
        geo.updateShowErrors(!geo.isComplete)
    }
}
