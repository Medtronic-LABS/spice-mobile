package org.medtroniclabs.uhis.ui.patient

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.data.model.ChipViewItemModel
import org.medtroniclabs.uhis.databinding.FragmentOnlineDashboardFilterBottomSheetDialogBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.ui.BaseBottomSheetDialogFragment
import org.medtroniclabs.uhis.ui.TagListCustomView
import org.medtroniclabs.uhis.ui.patient.viewmodel.OnlineDashboardViewModel

/**
 * Tele Support Patient Category filter for the Online Dashboard.
 *
 * Uses a small dedicated layout: title, category chips, Cancel, Apply.
 * Chips match other app filters via [TagListCustomView].
 * Options: All, Overdue, Missed Visit, LTF, Screening. Default is All.
 * Apply writes the category to the shared ViewModel. Cancel only closes.
 * The dashboard then reloads KPIs with the new `followUpType`.
 */
class OnlineDashboardFilterBottomSheetDialogFragment :
    BaseBottomSheetDialogFragment<FragmentOnlineDashboardFilterBottomSheetDialogBinding>(),
    View.OnClickListener {
    private val viewModel: OnlineDashboardViewModel by activityViewModels()
    private var categoryTagView by viewReference<TagListCustomView>()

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
     * Shows category chips and pre-selects the category already applied on the dashboard.
     */
    private fun initView() {
        val selected = viewModel.patientCategory.value ?: TeleSupportPatientCategory.ALL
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
            TeleSupportPatientCategory.entries.map { it.toChipItem() },
            listOf(selected.toChipItem()),
        )
        enableConfirm()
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

    private fun enableConfirm() {
        binding.btnApply.isEnabled = categoryTagView.getSelectedTags().isNotEmpty()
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
     * Saves the selected category and closes. The screen observes the ViewModel and reloads.
     */
    private fun applyFilter() {
        val selectedChip = categoryTagView.getSelectedTags().firstOrNull()
        val category = TeleSupportPatientCategory.fromApiValue(selectedChip?.type)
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
