package org.medtroniclabs.uhis.ui.dashboard

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.doOnPreDraw
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.captureAndShare
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
import org.medtroniclabs.uhis.common.DateUtils.DATE_ddMMyyyy
import org.medtroniclabs.uhis.common.ViewUtils
import org.medtroniclabs.uhis.data.CustomDateModel
import org.medtroniclabs.uhis.data.NCDUserDashboardResponse
import org.medtroniclabs.uhis.databinding.FragmentDashboardBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.dashboard.adapter.DashboardCardItem
import org.medtroniclabs.uhis.ui.dashboard.adapter.UserDashboardAdapter
import org.medtroniclabs.uhis.ui.dashboard.viewmodel.NCDDashBoardViewModel

@AndroidEntryPoint
class DashboardFragment : BaseFragment<FragmentDashboardBinding>(), View.OnClickListener {
    private val viewModel: NCDDashBoardViewModel by activityViewModels()
    private var dashboardFilterCount: Int = 0
    private var selectedDashboardTab by mutableStateOf(DashboardTab.SERVICES)

    /** Lowercased clinical workflow slugs from forms sync; gates NCD / eye / cataract tiles. */
    private var clinicalWorkflowNamesLower: Set<String> = emptySet()

    private fun workflowSlugsContain(vararg slug: String): Boolean = slug.any { candidate -> clinicalWorkflowNamesLower.contains(candidate.lowercase()) }

    private fun hasNcdWorkflow(): Boolean = workflowSlugsContain(MenuConstants.NCD_MENU_ID)

    private fun hasEyeCareWorkflow(): Boolean = workflowSlugsContain(MenuConstants.EYE_CARE_MENU_ID)

    private fun hasCataractWorkflow(): Boolean = workflowSlugsContain(MenuConstants.CATARACT_MENU_ID)

    /** FO/PO dashboard is limited to NCD, eye screening, and cataract KPIs only. */
    private fun isFoOrPoDashboard(): Boolean = CommonUtils.isFoOrPo()

    private fun shouldShowSkRmnchKpis(): Boolean = CommonUtils.isSk() && !isFoOrPoDashboard()

    private fun shouldShowNcdKpis(): Boolean = isFoOrPoDashboard() || hasNcdWorkflow()

    private fun shouldShowEyeCareKpis(): Boolean = isFoOrPoDashboard() || hasEyeCareWorkflow()

    private fun shouldShowCataractKpis(): Boolean = isFoOrPoDashboard() || hasCataractWorkflow()

    private fun reboundDashboardAfterClinicalWorkflowsLoaded() {
        val resource = viewModel.userDashboardDetails.value
        if (resource?.isSuccess() == true) {
            resource.data?.let { showView(false, it) }
        }
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentDashboardBinding = FragmentDashboardBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        setupDashboardTabs()
        clickListeners()
        applyTodayDefaultDatesToFields()
        attachObservers()
        viewModel.getMenus()
        viewModel.loadDashboardClinicalWorkflowGate()
        viewModel.loadLoggedInUserIdentity()
        if (CommonUtils.isCHCP()) {
            binding.llFilter?.root?.gone()
        }
    }

    private fun setupDashboardTabs() {
        if (!shouldShowSkRmnchKpis()) {
            binding.dashboardTabs?.gone()
            return
        }
        binding.dashboardTabs?.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                dashboardTabs(
                    selectedTab = selectedDashboardTab,
                    onTabSelected = { tab ->
                        if (selectedDashboardTab != tab) {
                            selectedDashboardTab = tab
                            viewModel.userDashboardDetails.value
                                ?.data
                                ?.let { showView(false, it) }
                        }
                    },
                )
            }
        }
    }

    private fun attachObservers() {
        viewModel.clinicalWorkflowNamesLowerLiveData.observe(viewLifecycleOwner) { names ->
            clinicalWorkflowNamesLower = names ?: emptySet()
            reboundDashboardAfterClinicalWorkflowsLoaded()
        }
        viewModel.getFilterLiveData().observe(viewLifecycleOwner) { filter ->
            var count = 0
            if (CommonUtils.isFoOrPo() && filter.filterSk != -1L) count++
            if (filter.filterBySs.isNotEmpty()) count++
            if (filter.filterBySubVillages.isNotEmpty()) count++
            dashboardFilterCount = count
            updateFilterButtonLabel(dashboardFilterCount)
            if (hasCompleteDateRange()) {
                loadDashboardWithCustomDateRange()
            }
        }
        viewModel.userDashboardDetails.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showProgress()
                }

                ResourceState.SUCCESS -> {
                    hideProgress()
                    resourceState.data?.let { entity ->
                        showView(false, entity)
                    }
                }

                ResourceState.ERROR -> {
                    hideProgress()
                    showErrorDialog(getString(R.string.error), resourceState.message.toString())
                }
            }
        }
        viewModel.loggedInUserIdentity.observe(viewLifecycleOwner) { identity ->
            showLoggedInUser(identity)
        }
        viewModel.triggerShareLiveData.observe(viewLifecycleOwner) {
            if (it) {
                binding.tvDateRange?.visible()
                if (!binding.tvUserInfo.text.isNullOrBlank()) {
                    binding.tvUserInfoCapture?.visible()
                }
                binding.llActivities?.doOnPreDraw {
                    viewLifecycleOwner.lifecycleScope.launch {
                        binding.llActivities?.captureAndShare(requireContext())
                        viewModel.shareDone()
                        binding.tvDateRange?.gone()
                        binding.tvUserInfoCapture?.gone()
                    }
                }
            }
        }
    }

    private fun showLoggedInUser(identity: DashboardUserIdentity?) {
        val label = identity?.let(::formatDashboardUserInfo)
        if (label.isNullOrBlank()) {
            binding.tvUserInfo.gone()
            binding.userInfoDivider.gone()
            binding.tvUserInfoCapture?.text = null
            return
        }
        binding.tvUserInfo.text = label
        binding.tvUserInfo.visible()
        binding.userInfoDivider.visible()
        binding.tvUserInfoCapture?.text = label
    }

    /**
     * Formats the footer as "User Info: Full Name (User ID)".
     */
    private fun formatDashboardUserInfo(identity: DashboardUserIdentity): String {
        val detail = when {
            identity.fullName.isNotBlank() && identity.userId.isNotBlank() -> {
                "${identity.fullName} (${identity.userId})"
            }

            identity.fullName.isNotBlank() -> {
                identity.fullName
            }

            else -> {
                "(${identity.userId})"
            }
        }
        return getString(R.string.user_info, detail)
    }

    private fun clickListeners() {
        binding.etFromDate.safeClickListener(this)
        binding.etToDate.safeClickListener(this)
        updateFilterButtonLabel(dashboardFilterCount)
        binding.llFilter?.btnFilter?.safeClickListener {
            DashboardFilterBottomSheetDialogFragment
                .newInstance()
                .show(childFragmentManager, DashboardFilterBottomSheetDialogFragment.TAG)
        }
    }

    private fun updateFilterButtonLabel(count: Int) {
        binding.llFilter?.btnFilter?.text =
            if (count > 0) {
                getString(R.string.filter_count, CommonUtils.formatCountForCurrentLocale(count))
            } else {
                getString(R.string.filter)
            }
    }

    private fun applyTodayDefaultDatesToFields() {
        val today = DateUtils.getTodayDateDDMMYYYY(DATE_ddMMyyyy)
        binding.etFromDate.text = today
        binding.etToDate.text = today
        binding.tvDateRange?.text = "${binding.etFromDate.text} - ${binding.etToDate.text}"
    }

    private fun hasCompleteDateRange(): Boolean =
        !binding.etFromDate.text.isNullOrEmpty() &&
            !binding.etToDate.text.isNullOrEmpty()

    /**
     * Returns true if the from-date is after to-date otherwise false.
     */
    private fun shouldResetToDate(newFromDate: String): Boolean {
        val currentToDate = binding.etToDate.text
            ?.toString()
            .orEmpty()
        if (currentToDate.isBlank()) return false

        val fromDateValue = DateUtils.convertStringToDate(newFromDate, DATE_ddMMyyyy)
        val toDateValue = DateUtils.convertStringToDate(currentToDate, DATE_ddMMyyyy)
        return fromDateValue?.after(toDateValue) == true
    }

    private fun resetCounts() {
        viewModel.userDashboardDetails.value
            ?.data
            ?.let { showView(true, it) }
    }

    private fun showView(
        customize: Boolean,
        entity: NCDUserDashboardResponse,
    ) {
        val userDashboardList = ArrayList<DashboardCardItem>()
        entity.let {
            if (selectedDashboardTab == DashboardTab.DEMOGRAPHIC && shouldShowSkRmnchKpis()) {
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_TOTAL_HOUSEHOLD,
                        getString(R.string.total_household),
                        it.householdRegisteredCount,
                        R.drawable.ic_registration,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_TOTAL_MEMBER,
                        getString(R.string.total_member),
                        it.memberRegisteredCount,
                        R.drawable.ic_registration,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_TOTAL_PREGNANT_WOMEN,
                        getString(R.string.total_pregnant_women),
                        it.pregnantWomenRegistrationCount,
                        R.drawable.ic_rmnch_tool,
                    ),
                )
                displayDashboardCards(customize, userDashboardList)
                return
            }
            if (shouldShowSkRmnchKpis()) {
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_PREGNANT_WOMEN_REGISTRATION,
                        getString(R.string.pregnant_women_registration),
                        it.pregnantWomenRegistrationCount,
                        R.drawable.ic_rmnch_tool,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_ANC,
                        getString(R.string.anc_dashboard),
                        it.ancCount,
                        R.drawable.ic_rmnch_tool,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_PW_REGISTERED_WITHIN_3_MONTHS_ANC,
                        getString(R.string.pw_registered_within_3_months_received_anc),
                        it.pwIdentifiedFirst4MonthsWithAncCount,
                        R.drawable.ic_rmnch_tool,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_ANC_3_PLUS,
                        getString(R.string.anc_3_plus_services),
                        it.anc3PlusCount,
                        R.drawable.ic_rmnch_tool,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_PREGNANCY_OUTCOME,
                        getString(R.string.pregnancy_outcome_dashboard),
                        it.pregnancyOutcomeCount,
                        R.drawable.ic_rmnch_tool,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_HIGH_RISK_PREGNANT_WOMEN,
                        getString(R.string.highrisk_pregnant_women),
                        it.highRiskPregnantWomenCount,
                        R.drawable.ic_referred,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_CHILD_VISIT,
                        getString(R.string.child_visit),
                        it.childVisitCount,
                        R.drawable.ic_child_under_5,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_HOUSEHOLD_REGISTERED,
                        getString(R.string.household_registered),
                        it.householdRegisteredCount,
                        R.drawable.ic_registration,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_FAMILY_PLANNING,
                        getString(R.string.family_planning_dashboard),
                        it.familyPlanningCount,
                        R.drawable.ic_family_planning,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_OTHER_SERVICES,
                        getString(R.string.dashboard_cd_services),
                        it.otherServicesCount,
                        R.drawable.ic_general_screener_tool,
                    ),
                )
            }
            if (shouldShowNcdKpis()) {
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_NCD_SCREENING,
                        getString(R.string.dashboard_ncd_screening),
                        it.ncdScreeningFirstServiceCount,
                        R.drawable.ic_ncd_tool,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_NCD_REFERRED_FOLLOWUP,
                        getString(R.string.dashboard_ncd_referred_followup),
                        it.ncdFollowUpReferralCount,
                        R.drawable.ic_referred,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_NCD_FOLLOW_UP_ASSESSMENT,
                        getString(R.string.dashboard_ncd_follow_up_assessment),
                        it.ncdFollowUpAssessmentCount,
                        R.drawable.ic_ncd_tool,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_TOTAL_NCD_SERVICES,
                        getString(R.string.dashboard_total_ncd_services),
                        it.totalNcdServicesCount,
                        R.drawable.ic_ncd_tool,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_LINKED_TO_CARE,
                        getString(R.string.linked_to_care),
                        it.linkedToCareCount,
                        R.drawable.ic_referred,
                    ),
                )
            }
            if (shouldShowEyeCareKpis()) {
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_TOTAL_EYE_SCREENING,
                        getString(R.string.dashboard_total_eye_screening),
                        it.eyeCareCount,
                        R.drawable.ic_eye_care,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_GLASSES_SOLD,
                        getString(R.string.dashboard_glasses_sold),
                        it.glassesSoldCustomStatusCount,
                        R.drawable.ic_eye_care,
                    ),
                )
            }
            if (shouldShowCataractKpis()) {
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_CATARACT_SCREENING,
                        getString(R.string.dashboard_cataract_screening),
                        it.cataractCount,
                        R.drawable.ic_eye_care,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_NCD_IN_CATARACT_CAMP,
                        getString(R.string.dashboard_ncd_in_cataract_camp),
                        it.ncdServicesInCataractCampCount,
                        R.drawable.ic_ncd_tool,
                    ),
                )
                userDashboardList.add(
                    DashboardCardItem(
                        DashboardConstants.CARD_REFERRED_FOR_OPERATION,
                        getString(R.string.dashboard_referred_for_operation),
                        it.patientsReferredForOperationCount,
                        R.drawable.ic_referred,
                    ),
                )
            }
        }
        displayDashboardCards(customize, userDashboardList)
    }

    private fun displayDashboardCards(
        customize: Boolean,
        dashboardCards: ArrayList<DashboardCardItem>,
    ) {
        binding.rvActivitiesList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = UserDashboardAdapter(customize, dashboardCards) {
                // Navigation from dashboard cards is intentionally disabled.
            }
        }
    }

    private fun showDatePickerDialog(
        isFromDate: Boolean,
        text: String?,
    ) {
        var date: Triple<Int?, Int?, Int?>? = null
        if (!text.isNullOrBlank()) {
            date = DateUtils.convertedMMMToddMM(text)
        }

        val fromDate = binding.etFromDate.text?.toString()

        val datePickerDialog = ViewUtils.showDatePicker(
            context = requireContext(),
            date = date,
            minDate = if (isFromDate) {
                null
            } else {
                DateUtils.convertDateToLong(
                    fromDate,
                    DATE_ddMMyyyy,
                )
            },
            maxDate = System.currentTimeMillis(),
        ) { _, year, month, dayOfMonth ->
            DateUtils
                .convertDateTimeToDate(
                    "$dayOfMonth-$month-$year",
                    DateUtils.DATE_FORMAT_ddMMyyyy,
                    DATE_ddMMyyyy,
                ).let { stringDate ->
                    if (isFromDate) {
                        resetCounts()
                        binding.etFromDate.text = stringDate
                        if (shouldResetToDate(stringDate)) {
                            binding.etToDate.text = getString(R.string.empty)
                        }
                    } else {
                        binding.etToDate.text = stringDate
                    }
                }
            if (hasCompleteDateRange()) {
                viewModel.setAnalyticsData(
                    eventName = AnalyticsDefinedParams.DASHBOARD_DATE_RANGE_APPLY_TRIGGERED,
                    additionalParams = mapOf(
                        AnalyticsDefinedParams.DASHBOARD_DATE_RANGE_FROM to binding.etFromDate.text?.toString(),
                        AnalyticsDefinedParams.DASHBOARD_DATE_RANGE_TO to binding.etToDate.text?.toString(),
                    ),
                )
                loadDashboardWithCustomDateRange()
            }
        }
        datePickerDialog.setButton(DialogInterface.BUTTON_POSITIVE, getString(R.string.okay)) { dg, _ ->
            datePickerDialog.onClick(dg, DialogInterface.BUTTON_POSITIVE)
        }

        datePickerDialog.setButton(DialogInterface.BUTTON_NEGATIVE, getString(R.string.cancel)) { dg, _ ->
            datePickerDialog.onClick(dg, DialogInterface.BUTTON_NEGATIVE)
        }
        datePickerDialog.show()
    }

    private fun loadDashboardWithCustomDateRange() {
        binding.tvDateRange?.text = "${binding.etFromDate.text} - ${binding.etToDate.text}"
        val endDate =
            DateUtils.convertStringToDate(binding.etToDate.text.toString(), DATE_ddMMyyyy)
        viewModel.fetchDashboardForDateRange(
            CustomDateModel(
                startDate =
                    DateUtils.convertDateTimeToDate(
                        binding.etFromDate.text.toString(),
                        DATE_ddMMyyyy,
                        DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        inUTC = true,
                    ),
                endDate =
                    DateUtils.getEndDate(
                        endDate,
                        DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        inUTC = true,
                    ),
            ),
        )
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            binding.etFromDate.id -> {
                showDatePickerDialog(true, binding.etFromDate.text.toString())
            }

            binding.etToDate.id -> {
                if (binding.etFromDate.text
                        .toString()
                        .isNotEmpty()
                ) {
                    showDatePickerDialog(false, binding.etToDate.text.toString())
                }
            }
        }
    }

    /**
     * Handled from activity
     */
    override fun getUserJourney(): String? = null

    companion object {
        const val TAG = "DashboardFragment"

        fun newInstance(): DashboardFragment = DashboardFragment()
    }
}
