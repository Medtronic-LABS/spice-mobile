package org.medtroniclabs.uhis.ui.assessment.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.databinding.FragmentAssessmentOtherServicesSummaryBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapter
import org.medtroniclabs.uhis.model.AssessmentSummaryModel
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.AssessmentCommonUtils
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import org.medtroniclabs.uhis.ui.assessment.OtherServices
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralStatus
import org.medtroniclabs.uhis.ui.assessment.viewmodel.AssessmentViewModel

@AndroidEntryPoint
class AssessmentOtherServicesSummaryFragment : BaseFragment<FragmentAssessmentOtherServicesSummaryBinding>(), View.OnClickListener {
    private val viewModel: AssessmentViewModel by activityViewModels()
    private var selectedFacilityType: String? = null

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentAssessmentOtherServicesSummaryBinding = FragmentAssessmentOtherServicesSummaryBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnDone.safeClickListener(this)
        updateReferralBanner()
        viewModel.assessmentStringLiveData.value?.let {
            createSummaryView(createListSummaryData(it))
        }
        setupFacilitySpinner()
    }

    override fun getUserJourney(): String = "${MenuConstants.OTHER_SERVICES} ${AnalyticsDefinedParams.SUMMARY} ${AnalyticsDefinedParams.SCREEN}"

    private fun updateReferralBanner() {
        val message =
            viewModel.otherAssessmentDetails[OtherServices.SK_FACING_MESSAGE] as? String
                ?: getString(R.string.not_referred)
        binding.riskResultLayout.text = message

        when {
            ReferralStatus.Referred.name == viewModel.referralStatus -> {
                binding.riskResultLayout.backgroundTintList =
                    ContextCompat.getColorStateList(requireContext(), R.color.attention_color)
                binding.facilityReferredGroup.visibility = View.VISIBLE
            }

            else -> {
                binding.riskResultLayout.backgroundTintList =
                    ContextCompat.getColorStateList(requireContext(), R.color.green_attention_color)
                binding.facilityReferredGroup.visibility = View.GONE
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun setupFacilitySpinner() {
        if (ReferralStatus.Referred.name != viewModel.referralStatus) return

        val facilityOptions =
            viewModel.otherAssessmentDetails[OtherServices.FACILITY_OPTIONS] as? List<String>
                ?: emptyList()
        if (facilityOptions.isEmpty()) return

        val siteList = ArrayList<Map<String, Any>>()
        siteList.add(
            hashMapOf(
                DefinedParams.ID to DefinedParams.DEFAULT_ID,
                DefinedParams.NAME to getString(R.string.please_select),
            ),
        )
        facilityOptions.forEach { facilityType ->
            siteList.add(
                hashMapOf(
                    DefinedParams.ID to facilityType,
                    DefinedParams.NAME to
                        OtherServices.facilityDisplayName(facilityType, requireContext()),
                ),
            )
        }

        val adapter = CustomSpinnerAdapter(requireContext())
        adapter.setData(siteList)
        binding.spFacilityType.adapter = adapter
        binding.spFacilityType.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long,
                ) {
                    val selectedItem = adapter.getData(position)
                    val selectedId = selectedItem?.get(DefinedParams.ID) as? String
                    selectedFacilityType =
                        if (selectedId.isNullOrBlank() || selectedId == DefinedParams.DEFAULT_ID) {
                            null
                        } else {
                            selectedId
                        }
                    binding.tvFacilityErrorMessage.visibility = View.GONE
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    selectedFacilityType = null
                }
            }
    }

    private fun createSummaryView(listSummaryData: MutableList<AssessmentSummaryModel>?) {
        listSummaryData?.let { summaryData ->
            binding.emptyErrorMessage.visibility = View.GONE
            binding.parentLayout.visibility = View.VISIBLE
            binding.parentLayout.removeAllViews()
            summaryData.forEach { item ->
                bindSummaryView(item.title, formatAnswer(item.value))
            }
        } ?: showErrorInSummary()
    }

    private fun formatAnswer(value: String?): String? =
        when (value?.lowercase()) {
            "yes" -> getString(R.string.yes)
            "no" -> getString(R.string.no)
            else -> value
        }

    private fun bindSummaryView(
        title: String?,
        value: String?,
    ) {
        binding.parentLayout.addView(
            AssessmentCommonUtils.addViewSummaryLayout(
                title,
                value,
                null,
                requireContext(),
            ),
        )
    }

    private fun createListSummaryData(data: String): MutableList<AssessmentSummaryModel>? =
        viewModel.formLayoutsLiveData.value
            ?.data
            ?.formLayout
            ?.filter { it.isSummary == true }
            ?.map { formLayout ->
                AssessmentSummaryModel(
                    title = formLayout.getSummaryTitle(isTranslationEnabled),
                    id = formLayout.id,
                    cultureValue = formLayout.titleCulture,
                    value =
                        AssessmentCommonUtils.getValueOfKeyFromMap(
                            StringConverter.stringToMap(data),
                            formLayout.id,
                            MenuConstants.OTHER_SERVICES.lowercase(),
                        ),
                )
            }?.toMutableList()

    private fun showErrorInSummary() {
        binding.emptyErrorMessage.visibility = View.VISIBLE
        binding.parentLayout.visibility = View.GONE
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnDone -> {
                if (ReferralStatus.Referred.name == viewModel.referralStatus &&
                    selectedFacilityType.isNullOrBlank()
                ) {
                    binding.tvFacilityErrorMessage.visibility = View.VISIBLE
                    return
                }
                selectedFacilityType?.let {
                    viewModel.otherAssessmentDetails[OtherServices.SELECTED_FACILITY_TYPE] = it
                    viewModel.otherAssessmentDetails[AssessmentDefinedParams.REFERRAL_FACILITY_TYPE] = it
                }
                withLocationCheck({
                    viewModel.fetchCurrentLocation(requireContext())
                    viewModel.updateOtherServicesAssessmentDetails()
                    viewModel.setAnalyticsData(
                        eventName = "${viewModel.eventName} ${AnalyticsDefinedParams.SUMMARY} ${AnalyticsDefinedParams.SUBMIT_BUTTON_TRIGGERED}",
                        isCompleted = true,
                    )
                })
            }
        }
    }

    fun getCurrentAnsweredStatus(): Boolean = viewModel.otherAssessmentDetails.isNotEmpty()

    companion object {
        const val TAG = "AssessmentOtherServicesSummaryFragment"
    }
}
