package org.medtroniclabs.uhis.ui.transfer.viewmodel

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.medtroniclabs.uhis.data.model.SubVillage
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity

/**
 * Division through village selection for transfer search.
 * Each level uses the user-data type: [DivisionEntity], [DistrictEntity],
 * [ChiefDomEntity] for upazila, [VillageEntity] for union, and [SubVillage].
 */
class GeoFilterState {
    private val divisionState = MutableStateFlow<DivisionEntity?>(null)
    private val districtState = MutableStateFlow<DistrictEntity?>(null)
    private val upazilaState = MutableStateFlow<ChiefDomEntity?>(null)
    private val unionState = MutableStateFlow<VillageEntity?>(null)
    private val villageState = MutableStateFlow<SubVillage?>(null)
    private val showErrorsState = MutableStateFlow(false)
    private val divisionOptionsState = MutableStateFlow<ImmutableList<DivisionEntity>>(persistentListOf())
    private val districtOptionsState = MutableStateFlow<ImmutableList<DistrictEntity>>(persistentListOf())
    private val upazilaOptionsState = MutableStateFlow<ImmutableList<ChiefDomEntity>>(persistentListOf())
    private val unionOptionsState = MutableStateFlow<ImmutableList<VillageEntity>>(persistentListOf())
    private val villageOptionsState = MutableStateFlow<ImmutableList<SubVillage>>(persistentListOf())

    val division: StateFlow<DivisionEntity?> = divisionState
    val district: StateFlow<DistrictEntity?> = districtState
    val upazila: StateFlow<ChiefDomEntity?> = upazilaState
    val union: StateFlow<VillageEntity?> = unionState
    val village: StateFlow<SubVillage?> = villageState
    val showErrors: StateFlow<Boolean> = showErrorsState

    val divisions: StateFlow<ImmutableList<DivisionEntity>> = divisionOptionsState.asStateFlow()

    val districts: StateFlow<ImmutableList<DistrictEntity>> = districtOptionsState.asStateFlow()
    val upazilas: StateFlow<ImmutableList<ChiefDomEntity>> = upazilaOptionsState.asStateFlow()
    val unions: StateFlow<ImmutableList<VillageEntity>> = unionOptionsState.asStateFlow()
    val villages: StateFlow<ImmutableList<SubVillage>> = villageOptionsState.asStateFlow()

    val isComplete: Boolean
        get() = villageState.value != null

    /**
     * Stores the divisions returned for transfer search.
     * Clears the division selection when it is no longer in that list.
     */
    fun setDivisionOptions(places: ImmutableList<DivisionEntity>) {
        divisionOptionsState.value = places
        val selectedId = divisionState.value?.id
        if (selectedId != null && places.none { it.id == selectedId }) {
            divisionState.value = null
            clearBelowDivision()
        }
    }

    /**
     * Stores the division and clears every level below it.
     */
    fun selectDivision(value: DivisionEntity) {
        divisionState.value = value
        clearBelowDivision()
    }

    /**
     * Stores the districts returned for the current division.
     * Clears the district selection when it is no longer in that list.
     */
    fun setDistrictOptions(places: ImmutableList<DistrictEntity>) {
        districtOptionsState.value = places
        val selectedId = districtState.value?.id
        if (selectedId != null && places.none { it.id == selectedId }) {
            districtState.value = null
            clearBelowDistrict()
        }
    }

    /**
     * Stores the district and clears every level below it.
     */
    fun selectDistrict(value: DistrictEntity) {
        districtState.value = value
        clearBelowDistrict()
    }

    /**
     * Stores the upazilas returned for the selected district.
     * Clears the upazila selection when it is no longer in that list.
     */
    fun setUpazilaOptions(places: ImmutableList<ChiefDomEntity>) {
        upazilaOptionsState.value = places
        val selectedId = upazilaState.value?.id
        if (selectedId != null && places.none { it.id == selectedId }) {
            upazilaState.value = null
            clearBelowUpazila()
        }
    }

    /**
     * Stores the upazila and clears every level below it.
     */
    fun selectUpazila(value: ChiefDomEntity) {
        upazilaState.value = value
        clearBelowUpazila()
    }

    /**
     * Stores the unions returned for the selected upazila.
     * Clears the union selection when it is no longer in that list.
     */
    fun setUnionOptions(places: ImmutableList<VillageEntity>) {
        unionOptionsState.value = places
        val selectedId = unionState.value?.id
        if (selectedId != null && places.none { it.id == selectedId }) {
            unionState.value = null
            clearBelowUnion()
        }
    }

    /**
     * Stores the union and clears the village.
     */
    fun selectUnion(value: VillageEntity) {
        unionState.value = value
        clearBelowUnion()
    }

    /**
     * Stores the villages returned for the selected union.
     * Clears the village selection when it is no longer in that list.
     */
    fun setVillageOptions(places: ImmutableList<SubVillage>) {
        villageOptionsState.value = places
        val selectedId = villageState.value?.id
        if (selectedId != null && places.none { it.id == selectedId }) {
            villageState.value = null
        }
    }

    /**
     * Stores the village and clears the incomplete-search error.
     */
    fun selectVillage(value: SubVillage) {
        villageState.value = value
        showErrorsState.value = false
    }

    /**
     * Shows or hides the incomplete-search error on the location dropdowns.
     */
    fun updateShowErrors(show: Boolean) {
        showErrorsState.value = show
    }

    private fun clearBelowDivision() {
        districtState.value = null
        districtOptionsState.value = persistentListOf()
        clearBelowDistrict()
    }

    private fun clearBelowDistrict() {
        upazilaState.value = null
        upazilaOptionsState.value = persistentListOf()
        clearBelowUpazila()
    }

    private fun clearBelowUpazila() {
        unionState.value = null
        unionOptionsState.value = persistentListOf()
        clearBelowUnion()
    }

    private fun clearBelowUnion() {
        villageState.value = null
        villageOptionsState.value = persistentListOf()
        showErrorsState.value = false
    }
}
