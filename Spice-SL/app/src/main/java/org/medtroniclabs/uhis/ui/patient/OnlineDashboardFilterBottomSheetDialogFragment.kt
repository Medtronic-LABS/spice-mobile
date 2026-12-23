package org.medtroniclabs.uhis.ui.patient

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.Spinner
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.collectOnLifecycle
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.data.model.ChipViewItemModel
import org.medtroniclabs.uhis.data.model.PatientFilterByDivisionDistrictUpazila
import org.medtroniclabs.uhis.databinding.FragmentOnlineDashboardFilterBottomSheetDialogBinding
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapter
import org.medtroniclabs.uhis.ui.BaseBottomSheetDialogFragment
import org.medtroniclabs.uhis.ui.TagListCustomView
import org.medtroniclabs.uhis.ui.patient.viewmodel.OnlineDashboardViewModel

/**
 * Online Dashboard filter.
 *
 * Nurse: Patient Category chips only, including Screening.
 * HE: assigned Upazila and Patient Category, including Screening. Upazila is optional.
 * TC: Division, District, Upazila, and Patient Category without Screening. Location is optional.
 * No location means all assigned Upazilas. Division-only or District-only filters KPIs to that location.
 * Apply stays disabled when a selected Division has no District, or a selected District has no Upazila.
 * Apply writes the selection to the shared ViewModel. Cancel only closes.
 */
class OnlineDashboardFilterBottomSheetDialogFragment :
    BaseBottomSheetDialogFragment<FragmentOnlineDashboardFilterBottomSheetDialogBinding>(),
    View.OnClickListener {
    private val viewModel: OnlineDashboardViewModel by activityViewModels()
    private var categoryTagView by viewReference<TagListCustomView>()
    private var divisionSpinnerAdapter: CustomSpinnerAdapter? = null
    private var districtSpinnerAdapter: CustomSpinnerAdapter? = null
    private var upazilaSpinnerAdapter: CustomSpinnerAdapter? = null
    private var locationPrefill: PatientFilterByDivisionDistrictUpazila? = null
    private var locationPrefillRestored = false

    companion object {
        const val TAG = "OnlineDashboardFilterBottomSheetDialogFragment"

        fun newInstance(): OnlineDashboardFilterBottomSheetDialogFragment = OnlineDashboardFilterBottomSheetDialogFragment()
    }

    override fun getTheme(): Int = R.style.DialogStyle

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme).apply {
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentOnlineDashboardFilterBottomSheetDialogBinding {
        binding = FragmentOnlineDashboardFilterBottomSheetDialogBinding.inflate(inflater, container, false)
        return binding
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        initView()
        initializeListeners()
    }

    /**
     * Shows Patient Category chips, then HE or TC location spinners when needed.
     * TC hides Screening. Nurse and HE keep it.
     * Restores the category already applied on the dashboard.
     */
    private fun initView() {
        val categories =
            if (CommonUtils.isTeleCounselor()) {
                TeleSupportPatientCategory.entries.filter { it != TeleSupportPatientCategory.SCREENING }
            } else {
                TeleSupportPatientCategory.entries
            }
        val selected =
            viewModel.patientCategory.value
                .takeIf { it in categories }
                ?: TeleSupportPatientCategory.ALL
        categoryTagView =
            TagListCustomView(
                binding.root.context,
                binding.categoryChipGroup,
                true,
                true,
            ) { _, _, _ ->
                enableConfirm()
            }
        categoryTagView.addChipItemList(
            categories.map { it.toChipItem() },
            listOf(selected.toChipItem()),
        )
        if (viewModel.isLocationDashboard) {
            initLocationFilter()
        }
        enableConfirm()
    }

    /**
     * Shows the Tele Support location include and loads spinner data.
     * HE hides Division and District, then loads assigned Upazilas.
     * TC loads Divisions first. District and Upazila appear after cascade.
     * None of these fields are required. Saved location is restored after lists load.
     */
    private fun initLocationFilter() {
        binding.lDivisionDistrictUpazila.root.isVisible = true
        locationPrefill = viewModel.location.value
        locationPrefillRestored = false
        binding.lDivisionDistrictUpazila.apply {
            upazilaSpinnerAdapter = CustomSpinnerAdapter(requireContext())
            spinnerUpazila.onItemSelectedListener = upazilaSelectedListener
            groupUpazila.visibility = View.GONE
            if (CommonUtils.isTeleCounselor()) {
                // TC cascade: Division change loads Districts, District change loads Upazilas.
                divisionSpinnerAdapter = CustomSpinnerAdapter(requireContext())
                districtSpinnerAdapter = CustomSpinnerAdapter(requireContext())
                spinnerDivision.onItemSelectedListener = tcLocationSelectedListener
                spinnerDistrict.onItemSelectedListener = tcLocationSelectedListener
                groupDistrict.visibility = View.GONE
                viewModel.resetChildLocationLists()
                viewModel.getDivisionList()
            } else {
                // HE has one district, so only Upazila is shown.
                tvDivision.visibility = View.GONE
                spinnerDivision.visibility = View.GONE
                groupDistrict.visibility = View.GONE
                viewModel.getHealthEducatorUpazilaList()
            }
        }
        attachLocationObservers()
    }

    /**
     * Fills location spinners when ViewModel lists arrive.
     * A null District or Upazila list means that spinner is still loading.
     * TC waits for Division, then District, then Upazila.
     * HE loads Upazila as soon as the assigned list arrives.
     */
    private fun attachLocationObservers() {
        if (CommonUtils.isTeleCounselor()) {
            viewModel.divisionList.collectOnLifecycle(viewLifecycleOwner) { divisions ->
                loadDivisionList(divisions)
            }
            viewModel.districtList.collectOnLifecycle(viewLifecycleOwner) { districts ->
                // Ignore a leftover District list until a Division is selected.
                if (districts == null || selectedDivisionId() == null) {
                    enableConfirm()
                    return@collectOnLifecycle
                }
                loadDistrictList(districts)
            }
        }
        viewModel.upazilaList.collectOnLifecycle(viewLifecycleOwner) { upazilas ->
            if (upazilas == null) {
                enableConfirm()
                return@collectOnLifecycle
            }
            // TC Upazila list is valid only after a District is selected.
            if (CommonUtils.isTeleCounselor() && selectedDistrictId() == null) {
                enableConfirm()
                return@collectOnLifecycle
            }
            loadUpazilaList(upazilas)
        }
    }

    /**
     * Returns the selected TC Division id, or null when Select is shown.
     */
    private fun selectedDivisionId(): Long? =
        selectedSpinnerId(
            binding.lDivisionDistrictUpazila.spinnerDivision,
            divisionSpinnerAdapter,
        )

    /**
     * Returns the selected TC District id, or null when Select is shown.
     */
    private fun selectedDistrictId(): Long? =
        selectedSpinnerId(
            binding.lDivisionDistrictUpazila.spinnerDistrict,
            districtSpinnerAdapter,
        )

    /**
     * HE and TC Upazila spinner listener.
     * Upazila change only updates Apply. It does not load another list.
     */
    private val upazilaSelectedListener =
        object : AdapterView.OnItemSelectedListener {
            /**
             * Rechecks Apply after the user picks or clears Upazila.
             */
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long,
            ) {
                enableConfirm()
            }

            /**
             * Rechecks Apply if the Upazila spinner has no selection.
             */
            override fun onNothingSelected(parent: AdapterView<*>?) {
                enableConfirm()
            }
        }

    /**
     * TC Division and District spinner listener.
     * Division change clears District and Upazila, then loads Districts.
     * District change clears Upazila, then loads Upazilas.
     */
    private val tcLocationSelectedListener =
        object : AdapterView.OnItemSelectedListener {
            /**
             * Runs the TC cascade for the spinner that changed, then updates Apply.
             */
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long,
            ) {
                when (parent?.id) {
                    R.id.spinnerDistrict -> {
                        clearUpazilaSelection()
                        if (position != 0) {
                            districtSpinnerAdapter?.getData(position)?.let {
                                viewModel.getUpazilaList(spinnerItemId(it))
                            }
                        }
                    }

                    R.id.spinnerDivision -> {
                        clearDistrictSelection()
                        if (position != 0) {
                            divisionSpinnerAdapter?.getData(position)?.let {
                                viewModel.getDistrictList(spinnerItemId(it))
                            }
                        } else {
                            viewModel.resetChildLocationLists()
                        }
                    }
                }
                enableConfirm()
            }

            /**
             * Rechecks Apply if a TC location spinner has no selection.
             */
            override fun onNothingSelected(parent: AdapterView<*>?) {
                enableConfirm()
            }
        }

    /**
     * Puts Divisions into the TC spinner and restores a saved Division when present.
     */
    private fun loadDivisionList(data: List<DivisionEntity>) {
        val list = spinnerItems(data.map { it.id to it.name })
        divisionSpinnerAdapter?.setData(list)
        binding.lDivisionDistrictUpazila.spinnerDivision.adapter = divisionSpinnerAdapter
        selectSpinnerItem(
            spinner = binding.lDivisionDistrictUpazila.spinnerDivision,
            list = list,
            selectedId = locationPrefill?.divisionId,
        )
        enableConfirm()
    }

    /**
     * Shows the District spinner and restores a saved District when present.
     */
    private fun loadDistrictList(data: List<DistrictEntity>) {
        val list = spinnerItems(data.map { it.id to it.name })
        districtSpinnerAdapter?.setData(list)
        binding.lDivisionDistrictUpazila.apply {
            spinnerDistrict.adapter = districtSpinnerAdapter
            groupDistrict.visibility = View.VISIBLE
        }
        selectSpinnerItem(
            spinner = binding.lDivisionDistrictUpazila.spinnerDistrict,
            list = list,
            selectedId = locationPrefill?.districtId,
        )
        enableConfirm()
    }

    /**
     * Shows the Upazila spinner and restores a saved Upazila when present.
     */
    private fun loadUpazilaList(data: List<ChiefDomEntity>) {
        val list = spinnerItems(data.map { it.id to it.name })
        upazilaSpinnerAdapter?.setData(list)
        binding.lDivisionDistrictUpazila.apply {
            spinnerUpazila.adapter = upazilaSpinnerAdapter
            groupUpazila.visibility = View.VISIBLE
        }
        selectSpinnerItem(
            spinner = binding.lDivisionDistrictUpazila.spinnerUpazila,
            list = list,
            selectedId = locationPrefill?.upazilaIds?.firstOrNull(),
        )
        enableConfirm()
    }

    /**
     * Builds spinner rows with Select first, then the given id and name pairs.
     */
    private fun spinnerItems(items: List<Pair<Long, String>>): ArrayList<Map<String, Any>> {
        val list = ArrayList<Map<String, Any>>()
        list.add(
            hashMapOf(
                DefinedParams.NAME to DefinedParams.DEFAULT_ID_LABEL,
                DefinedParams.ID to DefinedParams.DEFAULT_SELECT_ID,
            ),
        )
        items.forEach { (id, name) ->
            list.add(
                hashMapOf(
                    DefinedParams.ID to id,
                    DefinedParams.NAME to name,
                ),
            )
        }
        return list
    }

    /**
     * Selects the spinner row that matches [selectedId].
     * Leaves Select in place when the id is missing or not in the list.
     */
    private fun selectSpinnerItem(
        spinner: Spinner,
        list: List<Map<String, Any>>,
        selectedId: Long?,
    ) {
        val index = list.indexOfFirst { map ->
            map[DefinedParams.ID]?.let { CommonUtils.convertType(it) } == selectedId
        }
        if (index > 0) {
            spinner.setSelection(index, true)
        }
    }

    /**
     * Hides District and Upazila after the TC Division changes or is cleared.
     */
    private fun clearDistrictSelection() {
        binding.lDivisionDistrictUpazila.apply {
            spinnerDistrict.adapter = null
            groupDistrict.visibility = View.GONE
        }
        clearUpazilaSelection()
    }

    /**
     * Hides Upazila after the TC District changes or is cleared.
     */
    private fun clearUpazilaSelection() {
        binding.lDivisionDistrictUpazila.apply {
            spinnerUpazila.adapter = null
            groupUpazila.visibility = View.GONE
        }
    }

    /**
     * Chip `type` stores the API value. All uses null.
     */
    private fun TeleSupportPatientCategory.toChipItem(): ChipViewItemModel =
        ChipViewItemModel(
            id = ordinal.toLong(),
            name = getString(labelRes),
            cultureValue = getString(labelRes),
            type = apiValue,
        )

    /**
     * Reads the current location selection.
     * HE returns only the selected Upazila, or null.
     * TC can return Division only, District only, or a selected Upazila.
     * All Select returns null. Division-only or District-only is kept so KPIs can filter to that location.
     */
    private fun selectedLocation(): PatientFilterByDivisionDistrictUpazila? {
        val upazilaId = selectedSpinnerId(
            binding.lDivisionDistrictUpazila.spinnerUpazila,
            upazilaSpinnerAdapter,
        )
        if (CommonUtils.isHealthEducator()) {
            return upazilaId?.let { PatientFilterByDivisionDistrictUpazila(upazilaIds = listOf(it)) }
        }
        val divisionId = selectedSpinnerId(
            binding.lDivisionDistrictUpazila.spinnerDivision,
            divisionSpinnerAdapter,
        )
        val districtId = selectedSpinnerId(
            binding.lDivisionDistrictUpazila.spinnerDistrict,
            districtSpinnerAdapter,
        )
        if (divisionId == null && districtId == null && upazilaId == null) {
            return null
        }
        return PatientFilterByDivisionDistrictUpazila(
            divisionId = divisionId,
            districtId = districtId,
            upazilaIds = upazilaId?.let { listOf(it) },
        )
    }

    /**
     * Returns the selected spinner id, or null when the row is Select or empty.
     */
    private fun selectedSpinnerId(
        spinner: Spinner,
        adapter: CustomSpinnerAdapter?,
    ): Long? {
        if (spinner.selectedItemPosition < 0) {
            return null
        }
        val itemId = adapter
            ?.getData(spinner.selectedItemPosition)
            ?.let { spinnerItemId(it) }
            ?: DefinedParams.DEFAULT_SELECT_ID
        return itemId.takeIf { it != DefinedParams.DEFAULT_SELECT_ID }
    }

    /**
     * Reads the id stored on a spinner row.
     */
    private fun spinnerItemId(item: Map<String, Any>): Long = CommonUtils.convertType(item[DefinedParams.ID])

    /**
     * Enables Apply when a category is selected.
     * HE and TC also wait until a saved location is restored. Location stays optional.
     * TC Apply stays off when the selected Division has no District, or the
     * selected District has no Upazila.
     */
    private fun enableConfirm() {
        val hasCategory = categoryTagView.getSelectedTags().isNotEmpty()
        binding.btnApply.isEnabled = hasCategory && isLocationReady() && isLocationUsable()
    }

    /**
     * Returns false when TC picked a Division with no District, or a District
     * with no Upazila. Also waits until those child lists finish loading.
     */
    private fun isLocationUsable(): Boolean {
        if (!CommonUtils.isTeleCounselor()) {
            return true
        }
        if (selectedDivisionId() != null) {
            val districts = viewModel.districtList.value
            if (districts.isNullOrEmpty()) {
                return false
            }
        }
        if (selectedDistrictId() != null) {
            val upazilas = viewModel.upazilaList.value
            if (upazilas.isNullOrEmpty()) {
                return false
            }
        }
        return true
    }

    /**
     * Waits until a saved location is fully shown again, so Apply cannot drop District
     * or Upazila while those lists are still loading. Location itself stays optional.
     * After the saved location is restored, Apply stays available if the user changes it.
     */
    private fun isLocationReady(): Boolean {
        if (locationPrefill == null || locationPrefillRestored) {
            return true
        }
        if (selectedLocation() == locationPrefill) {
            locationPrefillRestored = true
            return true
        }
        return false
    }

    private fun initializeListeners() {
        binding.btnApply.safeClickListener(this)
        binding.btnCancel.safeClickListener(this)
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnApply -> {
                applyFilter()
            }

            R.id.btnCancel -> {
                viewModel.setAnalyticsData(
                    eventName = AnalyticsDefinedParams.DASHBOARD_FILTER_CANCEL_TRIGGERED,
                )
                dismiss()
            }
        }
    }

    /**
     * Saves the selected category and optional HE or TC location, then closes.
     * TC Division-only or District-only is saved here. The dashboard request
     * expands it to assigned Upazila ids so KPIs filter to that location.
     * Nurse saves Patient Category only. The screen observes the ViewModel and reloads.
     */
    private fun applyFilter() {
        val selectedChip = categoryTagView.getSelectedTags().firstOrNull()
        val category = TeleSupportPatientCategory.fromApiValue(selectedChip?.type)
        if (viewModel.isLocationDashboard) {
            viewModel.setLocation(selectedLocation())
        }
        viewModel.setAnalyticsData(
            eventName = AnalyticsDefinedParams.DASHBOARD_FILTER_APPLY_TRIGGERED,
            additionalParams = mapOf(
                AnalyticsDefinedParams.TELE_SUPPORT_FILTER to (category.apiValue ?: "ALL"),
            ),
        )
        viewModel.setPatientCategory(category)
        dismiss()
    }

    override fun getUserJourney(): String = AnalyticsDefinedParams.DASHBOARD_FILTER_DIALOG
}
