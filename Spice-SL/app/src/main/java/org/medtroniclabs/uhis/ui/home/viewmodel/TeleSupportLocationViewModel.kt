package org.medtroniclabs.uhis.ui.home.viewmodel

import androidx.compose.runtime.Immutable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.model.PatientFilterByDivisionDistrictUpazila
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.di.IoDispatcher
import org.medtroniclabs.uhis.repo.MedicalReviewRepository
import org.medtroniclabs.uhis.ui.BaseViewModel
import javax.inject.Inject

/**
 * Everything the mandatory Tele Support location prompt shows.
 *
 * Health Educators have a single district, so they pick only an upazila. Tele-counselors pick
 * division, district then upazila ([requiresDivision] and [requiresDistrict]).
 */
@Immutable
data class TeleSupportLocationState(
    val isVisible: Boolean = false,
    val requiresDivision: Boolean = false,
    val requiresDistrict: Boolean = false,
    val divisions: ImmutableList<DivisionEntity> = persistentListOf(),
    val districts: ImmutableList<DistrictEntity> = persistentListOf(),
    val upazilas: ImmutableList<ChiefDomEntity> = persistentListOf(),
    val division: DivisionEntity? = null,
    val district: DistrictEntity? = null,
    val upazila: ChiefDomEntity? = null,
) {
    /**
     * Proceed is allowed only when every field the role needs has a value.
     */
    val canProceed: Boolean
        get() = (!requiresDivision || division != null) &&
            (!requiresDistrict || district != null) &&
            upazila != null
}

/**
 * Drives the mandatory location prompt shown before Tele Support opens
 * (Health Educator and Tele-counselor). Lives with the Home fragment, so the open dialog and the
 * selections survive rotation.
 */
@HiltViewModel
class TeleSupportLocationViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository,
    @param:IoDispatcher override var dispatcherIO: CoroutineDispatcher,
) : BaseViewModel(dispatcherIO) {
    private val _state = MutableStateFlow(TeleSupportLocationState())
    val state: StateFlow<TeleSupportLocationState> = _state.asStateFlow()

    /**
     * Opens the prompt with nothing selected and loads the first list (divisions for
     * Tele-counselors, upazilas for Health Educators).
     */
    fun show(isTeleCounselor: Boolean) {
        _state.value = TeleSupportLocationState(
            isVisible = true,
            requiresDivision = isTeleCounselor,
            requiresDistrict = isTeleCounselor,
        )
        if (isTeleCounselor) {
            loadDivisions()
        } else {
            loadHealthEducatorUpazilas()
        }
    }

    /**
     * Closes the prompt without choosing a location.
     */
    fun dismiss() {
        _state.update { it.copy(isVisible = false) }
    }

    /**
     * Closes the prompt and returns the chosen location, or null if a required field is empty.
     */
    fun confirm(): PatientFilterByDivisionDistrictUpazila? {
        val current = _state.value
        val upazila = current.upazila
        if (!current.canProceed || upazila == null) return null
        dismiss()
        return PatientFilterByDivisionDistrictUpazila(
            divisionId = current.division?.id,
            districtId = current.district?.id.takeIf { current.requiresDistrict },
            upazilaIds = listOf(upazila.id),
        )
    }

    fun onDivisionSelected(division: DivisionEntity) {
        _state.update {
            it.copy(
                division = division,
                district = null,
                upazila = null,
                districts = persistentListOf(),
                upazilas = persistentListOf(),
            )
        }
        launch {
            val districts = medicalReviewRepo.getDistrictList().filter { it.divisionId == division.id }
            // Ignore a late result if the user has already picked another division.
            _state.update {
                if (it.division?.id == division.id) it.copy(districts = districts.toImmutableList()) else it
            }
        }
    }

    fun onDistrictSelected(district: DistrictEntity) {
        _state.update {
            it.copy(district = district, upazila = null, upazilas = persistentListOf())
        }
        launch {
            val upazilas = medicalReviewRepo.getChiefDomsByDistrictId(district.id)
            // Ignore a late result if the user has already picked another district.
            _state.update {
                if (it.district?.id == district.id) it.copy(upazilas = upazilas.toImmutableList()) else it
            }
        }
    }

    fun onUpazilaSelected(upazila: ChiefDomEntity) {
        _state.update { it.copy(upazila = upazila) }
    }

    private fun loadDivisions() {
        val countryId = SecuredPreference.getCountryId() ?: return
        launch {
            val divisions = medicalReviewRepo.getDivisionList(countryId)
            _state.update { it.copy(divisions = divisions.toImmutableList()) }
        }
    }

    /**
     * Health Educators have a single district, so its upazilas are listed directly.
     */
    private fun loadHealthEducatorUpazilas() {
        launch {
            val upazilas = medicalReviewRepo.getAllChiefDoms()
            _state.update { it.copy(upazilas = upazilas.toImmutableList()) }
        }
    }
}
