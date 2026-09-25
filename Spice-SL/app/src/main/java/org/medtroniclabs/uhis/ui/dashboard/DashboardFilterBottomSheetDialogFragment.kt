package org.medtroniclabs.uhis.ui.dashboard

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.fragment.app.activityViewModels
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.data.model.ChipViewItemModel
import org.medtroniclabs.uhis.databinding.FragmentFilterBottomSheetDialogBinding
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapter
import org.medtroniclabs.uhis.model.household.HouseHoldFilterUiData
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseBottomSheetDialogFragment
import org.medtroniclabs.uhis.ui.TagListCustomView
import org.medtroniclabs.uhis.ui.dashboard.viewmodel.NCDDashBoardViewModel

class DashboardFilterBottomSheetDialogFragment : BaseBottomSheetDialogFragment<FragmentFilterBottomSheetDialogBinding>(), View.OnClickListener {
    private var ssListTagView by viewReference<TagListCustomView>()
    private var subVillageListTagView by viewReference<TagListCustomView>()
    private var skSpinnerAdapter: CustomSpinnerAdapter? = null
    private var suppressSkSpinnerSelection: Boolean = false
    private var isFoPoFilterMode: Boolean = false
    private val viewModel: NCDDashBoardViewModel by activityViewModels()

    private var spinnerDataSet = false

    companion object {
        const val TAG = "DashboardFilterBottomSheetDialogFragment"
        private const val SK_SPINNER_PLACEHOLDER_ID = -1L

        fun newInstance(): DashboardFilterBottomSheetDialogFragment = DashboardFilterBottomSheetDialogFragment()
    }

    override fun getTheme(): Int = R.style.DialogStyle

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme).apply {
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentFilterBottomSheetDialogBinding {
        binding = FragmentFilterBottomSheetDialogBinding.inflate(inflater, container, false)
        return binding
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        initView()
        initializeListeners()
        attachObservers()
        if (isFoPoFilterMode) {
            viewModel.getFilterUiData()
        } else {
            viewModel.getShashtyaShebikas()
        }
    }

    private fun hasValidSkSelected(): Boolean {
        val adapter = skSpinnerAdapter ?: return false
        val position = binding.spShasthyaKormi.selectedItemPosition
        if (position < 0) return false
        val id = adapter.getData(position)?.get(DefinedParams.ID) as? Long ?: return false
        return id != SK_SPINNER_PLACEHOLDER_ID
    }

    private fun enableConfirm() {
        val isSsValid = ssListTagView.getSelectedTags().isNotEmpty()
        val isSubVillageValid = subVillageListTagView.getSelectedTags().isNotEmpty()
        val skOnlyValid = isFoPoFilterMode && hasValidSkSelected()
        binding.btnApply.isEnabled = isSsValid || isSubVillageValid || skOnlyValid
    }

    private fun initializeListeners() {
        binding.btnApply.safeClickListener(this)
        binding.btnCancel.safeClickListener(this)
    }

    private fun attachObservers() {
        if (isFoPoFilterMode) {
            viewModel.filterUiData.observe(viewLifecycleOwner) { resource ->
                when (resource.state) {
                    ResourceState.LOADING -> {
                        showLoading()
                    }

                    ResourceState.SUCCESS -> {
                        hideLoading()
                        resource.data?.let { data ->
                            bindSkSpinner(data)
                            val hasSsData = data.ssList.isNotEmpty()
                            if (hasSsData) {
                                binding.tvSsTitle.visible()
                                binding.ssChipGroup.visible()
                                hideVillage()
                                bindSsChips(data)
                            } else {
                                hideSS()
                                hideVillage()
                            }
                            enableConfirm()
                        }
                    }

                    ResourceState.ERROR -> {
                        hideLoading()
                        enableConfirm()
                    }
                }
            }
        }

        if (!isFoPoFilterMode) {
            viewModel.shashthyaShebikasLiveData.observe(viewLifecycleOwner) {
                ssListTagView.addChipItemList(
                    it,
                    viewModel.getFilterLiveData().value?.filterBySs,
                )
            }
            // Village chips after SS are for non-PO/FO only; PO/FO filter is SK/SS only.
            viewModel.subVillagesLiveData.observe(viewLifecycleOwner) {
                binding.subVillageChipGroup.clearCheck()
                if (it.isEmpty()) {
                    hideVillage()
                } else {
                    binding.tvSubVillage.post {
                        binding.tvSubVillage.visible()
                        binding.subVillageChipGroup.visible()
                    }
                }
                subVillageListTagView.addChipItemList(
                    it,
                    viewModel.getFilterLiveData().value?.filterBySubVillages,
                )
            }
        }
    }

    private fun initView() {
        isFoPoFilterMode = viewModel.isFoPo

        binding.tvRegistrationStatus.gone()
        binding.registrationStatusChipGroup.gone()
        hideVillage()

        if (isFoPoFilterMode) {
            binding.tvVillageTitle.visible()
            binding.tvVillageTitle.setText(R.string.shasthya_kormi_sk)
            binding.villageChipGroup.gone()
            binding.spShasthyaKormi.visible()
            binding.tvSsTitle.gone()
            binding.ssChipGroup.gone()

            skSpinnerAdapter = CustomSpinnerAdapter(requireContext())
            binding.spShasthyaKormi.adapter = skSpinnerAdapter
            binding.spShasthyaKormi.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>?,
                        view: View?,
                        position: Int,
                        id: Long,
                    ) {
                        if (suppressSkSpinnerSelection) return
                        val adapter = skSpinnerAdapter ?: run {
                            enableConfirm()
                            return
                        }
                        val kormiId = adapter.getData(position)?.get(DefinedParams.ID) as? Long
                        if (kormiId == null || kormiId == SK_SPINNER_PLACEHOLDER_ID) {
                            hideSS()
                            hideVillage()
                            enableConfirm()
                            return
                        }
                        viewModel.loadSsListForSelectedKormi(kormiId)
                        enableConfirm()
                    }

                    override fun onNothingSelected(parent: AdapterView<*>?) {
                        // no-op
                    }
                }
        } else {
            binding.tvVillageTitle.gone()
            binding.villageChipGroup.gone()
            binding.spShasthyaKormi.gone()
            binding.tvSsTitle.visible()
            binding.ssChipGroup.visible()
            skSpinnerAdapter = null
        }

        ssListTagView = TagListCustomView(binding.root.context, binding.ssChipGroup, true) { _, _, _ ->
            if (isFoPoFilterMode) {
                // PO/FO: no village selection after SS.
                hideVillage()
            } else if (ssListTagView.getSelectedTags().isEmpty()) {
                hideVillage()
            } else {
                viewModel.onShashtyaShebikaSelected(ssListTagView.getSelectedTags())
            }
            enableConfirm()
        }
        subVillageListTagView = TagListCustomView(binding.root.context, binding.subVillageChipGroup) { _, _, _ ->
            enableConfirm()
        }
    }

    private fun hideVillage() {
        binding.tvSubVillage.gone()
        binding.subVillageChipGroup.gone()
        binding.subVillageChipGroup.clearCheck()
    }

    private fun hideSS() {
        binding.tvSsTitle.gone()
        binding.ssChipGroup.gone()
        binding.ssChipGroup.clearCheck()
    }

    private fun bindSkSpinner(data: HouseHoldFilterUiData) {
        val adapter = skSpinnerAdapter ?: return
        if (spinnerDataSet) return
        spinnerDataSet = true
        val placeholder =
            linkedMapOf<String, Any>(
                DefinedParams.ID to SK_SPINNER_PLACEHOLDER_ID,
                DefinedParams.NAME to getString(R.string.please_select),
                DefinedParams.CULTURE_VALUE to getString(R.string.please_select),
            )
        val items = arrayListOf<Map<String, Any>>(placeholder)
        data.skList.forEach { k ->
            val label =
                listOf(k.firstName, k.lastName)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                    .trim()
                    .ifEmpty { k.username.orEmpty() }
                    .ifEmpty { k.phoneNumber.orEmpty() }
                    .ifEmpty { k.id.toString() }
            items.add(
                linkedMapOf(
                    DefinedParams.ID to k.id,
                    DefinedParams.NAME to label,
                    DefinedParams.CULTURE_VALUE to label,
                ),
            )
        }
        suppressSkSpinnerSelection = true
        adapter.setData(items)
        binding.spShasthyaKormi.adapter = adapter
        val selectedIdx =
            viewModel.getFilterLiveData().value?.filterSk?.let { kid ->
                if (kid == -1L) -1 else adapter.getIndexOfItem(kid)
            } ?: -1
        val position = if (selectedIdx >= 0) selectedIdx else 0
        binding.spShasthyaKormi.setSelection(position, false)
        binding.spShasthyaKormi.post {
            suppressSkSpinnerSelection = false
        }
    }

    private fun bindSsChips(data: HouseHoldFilterUiData) {
        val ssList =
            data.ssList.map {
                val name =
                    if (it.ssId.isNullOrBlank()) {
                        it.name
                    } else {
                        "${it.ssId} - ${it.name}"
                    }
                ChipViewItemModel(
                    id = it.id,
                    name = name,
                )
            }
        ssListTagView.addChipItemList(
            ssList,
            viewModel.getFilterLiveData().value?.filterBySs,
        )
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnApply -> {
                applyFilter()
            }

            R.id.btnCancel -> {
                viewModel.setAnalyticsData(eventName = AnalyticsDefinedParams.DASHBOARD_FILTER_CANCEL_TRIGGERED)
                viewModel.setFilterLiveData(
                    ssFilter = listOf(),
                    subVillagesFilter = listOf(),
                    filterSk = -1,
                )
                ssListTagView.clearSelection()
                subVillageListTagView.clearSelection()
                hideVillage()
                if (isFoPoFilterMode) {
                    suppressSkSpinnerSelection = true
                    binding.spShasthyaKormi.setSelection(0, false)
                    binding.spShasthyaKormi.post {
                        suppressSkSpinnerSelection = false
                    }
                }
                dismiss()
            }
        }
    }

    private fun applyFilter() {
        val ssSelection = ssListTagView.getSelectedTags()
        // PO/FO filter UI has no village step, so do not send village ids.
        val subSelection =
            if (isFoPoFilterMode) {
                emptyList()
            } else {
                subVillageListTagView.getSelectedTags()
            }
        val filterSk = if (isFoPoFilterMode && hasValidSkSelected()) {
            val position = binding.spShasthyaKormi.selectedItemPosition
            skSpinnerAdapter?.getData(position)?.get(DefinedParams.ID) as? Long
        } else {
            null
        }
        viewModel.setAnalyticsData(
            eventName = AnalyticsDefinedParams.DASHBOARD_FILTER_APPLY_TRIGGERED,
            additionalParams = mapOf(
                AnalyticsDefinedParams.APPLIED_FILTERS to getAppliedFiltersSummary(ssSelection, subSelection, filterSk),
            ),
        )
        viewModel.setFilterLiveData(
            ssFilter = ssSelection,
            subVillagesFilter = subSelection,
            filterSk = filterSk ?: if (isFoPoFilterMode) -1 else null,
        )
        dismiss()
    }

    private fun getAppliedFiltersSummary(
        ssSelection: List<ChipViewItemModel>,
        subVillageSelection: List<ChipViewItemModel>,
        filterSk: Long?,
    ): String {
        val parts = mutableListOf<String>()
        if (ssSelection.isNotEmpty()) {
            parts.add("shashtyaShebika=${ssSelection.joinToString(",") { it.name }}")
        }
        if (subVillageSelection.isNotEmpty()) {
            parts.add("subVillage=${subVillageSelection.joinToString(",") { it.name }}")
        }
        filterSk?.let { parts.add("shasthyaKormi=$it") }
        return if (parts.isEmpty()) "No filters applied" else parts.joinToString(", ")
    }

    private fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    private fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }

    override fun getUserJourney(): String = AnalyticsDefinedParams.DASHBOARD_FILTER_DIALOG
}
