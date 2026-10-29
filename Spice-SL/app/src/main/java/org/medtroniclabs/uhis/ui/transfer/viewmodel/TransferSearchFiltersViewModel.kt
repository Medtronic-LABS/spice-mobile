package org.medtroniclabs.uhis.ui.transfer.viewmodel

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.data.model.SubVillage
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.repo.TransferRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import org.medtroniclabs.uhis.ui.transfer.model.AgeRangeFilter
import org.medtroniclabs.uhis.ui.transfer.model.GenderFilter
import org.medtroniclabs.uhis.ui.transfer.model.SearchLocation
import org.medtroniclabs.uhis.ui.transfer.navigation.MemberResults
import javax.inject.Inject

enum class GeoOptionsLevel {
    DIVISION,
    DISTRICT,
    UPAZILA,
    UNION,
    VILLAGE,
}

sealed interface GeoOptionsLoadState {
    data object Idle : GeoOptionsLoadState

    data class Loading(val level: GeoOptionsLevel) : GeoOptionsLoadState

    data class Success(val level: GeoOptionsLevel) : GeoOptionsLoadState

    data class Error(val level: GeoOptionsLevel) : GeoOptionsLoadState
}

/**
 * Location filters for member and household search.
 * Gender and age are used only by the member flow.
 */
@HiltViewModel
class TransferSearchFiltersViewModel @Inject constructor(
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
    private val transferRepository: TransferRepository,
) : BaseViewModel(dispatcherIO) {
    val geo = GeoFilterState()

    private val genderFilterState = MutableStateFlow(GenderFilter.ANY)
    val genderFilter: StateFlow<GenderFilter> = genderFilterState.asStateFlow()

    private val ageRangeFilterState = MutableStateFlow(AgeRangeFilter.ANY)
    val ageRangeFilter: StateFlow<AgeRangeFilter> = ageRangeFilterState.asStateFlow()

    private val geoOptionsLoadState = MutableStateFlow<GeoOptionsLoadState>(GeoOptionsLoadState.Idle)
    val geoOptionsState: StateFlow<GeoOptionsLoadState> = geoOptionsLoadState.asStateFlow()

    private var districtOptionsJob: Job? = null
    private var upazilaOptionsJob: Job? = null
    private var unionOptionsJob: Job? = null
    private var villageOptionsJob: Job? = null

    init {
        loadDivisions()
    }

    /**
     * Loads divisions and stores them as the division dropdown options.
     */
    private fun loadDivisions() {
        viewModelScope.launch(dispatcherIO) {
            geoOptionsLoadState.value = GeoOptionsLoadState.Loading(GeoOptionsLevel.DIVISION)
            val result = transferRepository.getDivisions()
            if (result.isSuccess()) {
                geo.setDivisionOptions(result.data.orEmpty().toImmutableList())
                geoOptionsLoadState.value = GeoOptionsLoadState.Success(GeoOptionsLevel.DIVISION)
            } else {
                geoOptionsLoadState.value = GeoOptionsLoadState.Error(GeoOptionsLevel.DIVISION)
            }
        }
    }

    /** Stores the division, clears lower selections, and loads its districts. */
    fun selectDivision(value: DivisionEntity) {
        geo.selectDivision(value)
        cancelDistrictAndBelow()
        districtOptionsJob =
            loadChildOptions(
                level = GeoOptionsLevel.DISTRICT,
                parentId = value.id,
                isCurrent = { geo.division.value?.id == value.id },
                load = transferRepository::getDistricts,
                applyOptions = geo::setDistrictOptions,
            )
    }

    /** Stores the district, clears lower selections, and loads its upazilas. */
    fun selectDistrict(value: DistrictEntity) {
        geo.selectDistrict(value)
        cancelUpazilaAndBelow()
        upazilaOptionsJob =
            loadChildOptions(
                level = GeoOptionsLevel.UPAZILA,
                parentId = value.id,
                isCurrent = { geo.district.value?.id == value.id },
                load = transferRepository::getUpazilas,
                applyOptions = geo::setUpazilaOptions,
            )
    }

    /** Stores the upazila, clears lower selections, and loads its unions. */
    fun selectUpazila(value: ChiefDomEntity) {
        geo.selectUpazila(value)
        cancelUnionAndBelow()
        unionOptionsJob =
            loadChildOptions(
                level = GeoOptionsLevel.UNION,
                parentId = value.id,
                isCurrent = { geo.upazila.value?.id == value.id },
                load = transferRepository::getUnions,
                applyOptions = geo::setUnionOptions,
            )
    }

    /** Stores the union, clears the village, and loads its villages. */
    fun selectUnion(value: VillageEntity) {
        geo.selectUnion(value)
        villageOptionsJob?.cancel()
        villageOptionsJob =
            loadChildOptions(
                level = GeoOptionsLevel.VILLAGE,
                parentId = value.id,
                isCurrent = { geo.union.value?.id == value.id },
                load = transferRepository::getVillages,
                applyOptions = geo::setVillageOptions,
            )
    }

    /** Stores the selected village. */
    fun selectVillage(value: SubVillage) {
        geo.selectVillage(value)
    }

    private fun <Child> loadChildOptions(
        level: GeoOptionsLevel,
        parentId: Long,
        isCurrent: () -> Boolean,
        load: suspend (Long) -> Resource<List<Child>>,
        applyOptions: (ImmutableList<Child>) -> Unit,
    ): Job =
        viewModelScope.launch(dispatcherIO) {
            geoOptionsLoadState.value = GeoOptionsLoadState.Loading(level)
            val result = load(parentId)
            if (!isCurrent()) return@launch
            if (result.isSuccess()) {
                applyOptions(result.data.orEmpty().toImmutableList())
                geoOptionsLoadState.value = GeoOptionsLoadState.Success(level)
            } else {
                geoOptionsLoadState.value = GeoOptionsLoadState.Error(level)
            }
        }

    /** Retries the location-options request that most recently failed. */
    fun retryGeoOptions() {
        when ((geoOptionsLoadState.value as? GeoOptionsLoadState.Error)?.level) {
            GeoOptionsLevel.DIVISION -> loadDivisions()
            GeoOptionsLevel.DISTRICT -> geo.division.value?.let(::selectDivision)
            GeoOptionsLevel.UPAZILA -> geo.district.value?.let(::selectDistrict)
            GeoOptionsLevel.UNION -> geo.upazila.value?.let(::selectUpazila)
            GeoOptionsLevel.VILLAGE -> geo.union.value?.let(::selectUnion)
            null -> Unit
        }
    }

    private fun cancelDistrictAndBelow() {
        districtOptionsJob?.cancel()
        cancelUpazilaAndBelow()
    }

    private fun cancelUpazilaAndBelow() {
        upazilaOptionsJob?.cancel()
        cancelUnionAndBelow()
    }

    private fun cancelUnionAndBelow() {
        unionOptionsJob?.cancel()
        villageOptionsJob?.cancel()
    }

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
     * Region chosen on search. Null until every level has been chosen.
     * Member and household results both receive this.
     */
    fun searchLocation(): SearchLocation? {
        val divisionId = geo.division.value?.id ?: return null
        val districtId = geo.district.value?.id ?: return null
        val upazilaId = geo.upazila.value?.id ?: return null
        val unionId = geo.union.value?.id ?: return null
        val villageId = geo.village.value?.id ?: return null
        return SearchLocation(
            divisionId = divisionId,
            districtId = districtId,
            upazilaId = upazilaId,
            unionId = unionId,
            villageId = villageId,
        )
    }

    /**
     * Member results route for the current region, gender, and age range.
     * Null until every location level has been chosen.
     */
    fun memberResults(): MemberResults? {
        val location = searchLocation() ?: return null
        return MemberResults(
            location = location,
            gender = genderFilterState.value,
            ageRange = ageRangeFilterState.value,
        )
    }

    /**
     * Marks the location dropdowns when Search is tapped before a village is chosen.
     */
    fun validateSearch() {
        geo.updateShowErrors(!geo.isComplete)
    }
}
