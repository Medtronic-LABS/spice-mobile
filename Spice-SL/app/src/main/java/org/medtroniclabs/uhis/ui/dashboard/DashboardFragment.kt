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
import org.medtroniclabs.uhis.common.DateUtils.DATE_TIME_DISPLAY_FORMAT
import org.medtroniclabs.uhis.common.DateUtils.DATE_ddMMyyyy
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.common.ViewUtils
import org.medtroniclabs.uhis.data.CustomDateModel
import org.medtroniclabs.uhis.data.NCDUserDashboardResponse
import org.medtroniclabs.uhis.databinding.FragmentDashboardBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.dashboard.viewmodel.NCDDashBoardViewModel
import org.medtroniclabs.uhis.workflow.WorkflowRegistry
import java.util.Locale
import kotlin.math.roundToInt

/**
 * In-app dashboard of locally computed KPI cards.
 *
 * Each card's label, visibility rule and count calculation is documented in
 * `docs/dashboard_kpi_calculation.md`. Update that doc whenever a card, its visibility,
 * or the queries behind it change.
 */
@AndroidEntryPoint
class DashboardFragment : BaseFragment<FragmentDashboardBinding>(), View.OnClickListener {
    private val viewModel: NCDDashBoardViewModel by activityViewModels()
    private var dashboardFilterCount: Int = 0
    private var selectedDashboardTab by mutableStateOf(DashboardTab.SERVICES)
    private var selectedProgrammeGroup by mutableStateOf(programmeGroups().first { it != DashboardProgrammeGroup.ALL })

    /** Lowercased clinical workflow slugs from forms sync; gates NCD / eye / cataract tiles. */
    private var clinicalWorkflowNamesLower: Set<String> = emptySet()

    /** Inputs to [DashboardGating]; read when a card list is built, so role and facility changes are picked up. */
    private fun gateContext() =
        DashboardGateContext(
            isSk = CommonUtils.isSk(),
            isFoOrPo = CommonUtils.isFoOrPo(),
            workflowSlugsLower = clinicalWorkflowNamesLower,
            isNcd360Facility = viewModel.isNCD360Facility(),
            isChcp = CommonUtils.isCHCP(),
            capabilities = WorkflowRegistry.enabledCapabilities(),
            manifestsEnabled = WorkflowRegistry.usesManifests(),
        )

    private fun shouldShowSkRmnchKpis(): Boolean = DashboardGating.showSkRmnchKpis(gateContext())

    private fun shouldShowTeleSupportKpis(): Boolean = DashboardGating.showTeleSupportKpis(gateContext())

    private fun programmeGroups(): List<DashboardProgrammeGroup> = dashboardProgrammeGroupsFor(CommonUtils.isCHCP())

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
        setupProgrammeGroups()
        clickListeners()
        applyTodayDefaultDatesToFields()
        attachObservers()
        viewModel.loadDashboardClinicalWorkflowGate()
        viewModel.loadLoggedInUserIdentity()
        bindLastSyncedFooter()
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
                            updateProgrammeGroupVisibility()
                            viewModel.userDashboardDetails.value
                                ?.data
                                ?.let { showView(false, it) }
                        }
                    },
                )
            }
        }
    }

    private fun setupProgrammeGroups() {
        if (!shouldShowTeleSupportKpis()) {
            binding.programmeGroups.gone()
            return
        }
        binding.programmeGroups.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                DashboardProgrammeGroups(
                    groups = programmeGroups(),
                    selectedGroup = selectedProgrammeGroup,
                    onGroupSelected = { group ->
                        if (selectedProgrammeGroup != group) {
                            selectedProgrammeGroup = group
                            viewModel.userDashboardDetails.value
                                ?.data
                                ?.let { showView(false, it) }
                        }
                    },
                )
            }
        }
        updateProgrammeGroupVisibility()
    }

    private fun updateProgrammeGroupVisibility() {
        val showGroups = shouldShowTeleSupportKpis() && selectedDashboardTab == DashboardTab.SERVICES
        if (showGroups) {
            binding.programmeGroups.visible()
        } else {
            binding.programmeGroups.gone()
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
                binding.tvLastSyncedCapture.visible()
                val captureView = binding.llActivities
                val dateRangeCapture = binding.tvDateRange
                val userInfoCapture = binding.tvUserInfoCapture
                val lastSyncedCapture = binding.tvLastSyncedCapture
                captureView.doOnPreDraw {
                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            if (isAdded) {
                                captureView.captureAndShare(requireContext())
                            }
                        } finally {
                            // The date range and logged-in user are included in the image only.
                            // Restore the dashboard even when bitmap creation or the share sheet fails.
                            dateRangeCapture?.gone()
                            userInfoCapture?.gone()
                            lastSyncedCapture.gone()
                            viewModel.shareDone()
                        }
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
     * Last successful sync under User Info (same as offline sync dialog).
     * Loaded separately from [showLoggedInUser] — not tied to user-info identity.
     */
    private fun bindLastSyncedFooter() {
        val formattedDateTime = DateUtils
            .convertToTimestamp(
                SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name),
            )?.let { DateUtils.formatDateToDisplayFormat(it, DATE_TIME_DISPLAY_FORMAT) }
            ?: "--"

        val label = getString(R.string.last_synced_at) + formattedDateTime

        binding.tvLastSynced.apply {
            text = label
            visible()
        }
        binding.tvLastSyncedCapture.text = label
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
        if (selectedDashboardTab == DashboardTab.DEMOGRAPHIC && shouldShowSkRmnchKpis()) {
            displayDashboardCards(customize, demographicRows(entity))
            return
        }
        val gate = gateContext()
        val cardsByGroup = mapOf(
            DashboardProgrammeGroup.RMNCH to rmnchCards(entity),
            DashboardProgrammeGroup.NCD to ncdCards(entity),
            DashboardProgrammeGroup.EYE to eyeCards(entity),
            DashboardProgrammeGroup.CD to cdCards(entity),
            DashboardProgrammeGroup.TELE_SUPPORT to teleSupportCards(entity),
        ).mapValues { (_, cards) -> cards.filter { DashboardGating.isCardVisible(it.key, gate) } }
        val isTeleSupportSelected = selectedProgrammeGroup == DashboardProgrammeGroup.TELE_SUPPORT
        val rows = if (shouldShowSkRmnchKpis() || isTeleSupportSelected) {
            dashboardRowsForSelection(
                selected = selectedProgrammeGroup,
                cardsByGroup = cardsByGroup,
                headingTitle = { group -> getString(group.labelRes) },
            )
        } else {
            // One flat list of every other card; for a CHCP this is the NCD tab.
            (cardsByGroup - DashboardProgrammeGroup.TELE_SUPPORT).values.flatMap { cards -> cards.map { DashboardRow.Card(it) } }
        }
        displayDashboardCards(customize, rows)
    }

    private fun demographicRows(entity: NCDUserDashboardResponse): List<DashboardRow> =
        listOf(
            dashboardCard(
                DashboardConstants.CARD_TOTAL_HOUSEHOLD,
                R.string.total_household,
                entity.householdRegisteredCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_TOTAL_MEMBER,
                R.string.total_member,
                entity.memberRegisteredCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_TOTAL_PREGNANT_WOMEN,
                R.string.total_pregnant_women,
                entity.pregnantWomenRegistrationCount,
            ),
        ).map { DashboardRow.Card(it) }

    private fun rmnchCards(entity: NCDUserDashboardResponse): List<DashboardCardItem> =
        listOf(
            dashboardCard(
                DashboardConstants.CARD_PREGNANT_WOMEN_REGISTRATION,
                R.string.pregnant_women_registration,
                entity.pregnantWomenRegistrationCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_ANC,
                R.string.anc_dashboard,
                entity.ancCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_PW_REGISTERED_WITHIN_3_MONTHS_ANC,
                R.string.pw_registered_within_3_months_received_anc,
                entity.pwIdentifiedFirst4MonthsWithAncCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_ANC_3_PLUS,
                R.string.anc_3_plus_services,
                entity.anc3PlusCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_PREGNANCY_OUTCOME,
                R.string.pregnancy_outcome_dashboard,
                entity.pregnancyOutcomeCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_PNC_WITHIN_72_HOURS,
                R.string.pnc_within_72_hours,
                entity.pncWithin72HoursCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_PNC_AFTER_72_HOURS,
                R.string.pnc_after_72_hours,
                entity.pncAfter72HoursCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_HIGH_RISK_PREGNANT_WOMEN,
                R.string.highrisk_pregnant_women,
                entity.highRiskPregnantWomenCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_CHILD_VISIT,
                R.string.child_visit,
                entity.childVisitCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_HOUSEHOLD_REGISTERED,
                R.string.household_registered,
                entity.householdRegisteredCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_FAMILY_PLANNING,
                R.string.family_planning_dashboard,
                entity.familyPlanningCount,
            ),
        )

    private fun ncdCards(entity: NCDUserDashboardResponse): List<DashboardCardItem> =
        listOf(
            dashboardCard(
                DashboardConstants.CARD_NCD_SCREENING,
                R.string.dashboard_ncd_screening,
                entity.ncdScreeningFirstServiceCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_NCD_REFERRED_FOLLOWUP,
                R.string.dashboard_ncd_referred_followup,
                entity.ncdFollowUpReferralCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_NCD_FOLLOW_UP_ASSESSMENT,
                R.string.dashboard_ncd_follow_up_assessment,
                entity.ncdFollowUpAssessmentCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_TOTAL_NCD_SERVICES,
                R.string.dashboard_total_ncd_services,
                entity.totalNcdServicesCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_LINKED_TO_CARE,
                R.string.linked_to_care,
                entity.linkedToCareCount,
            ),
        )

    private fun eyeCards(entity: NCDUserDashboardResponse): List<DashboardCardItem> {
        val isFoOrPo = CommonUtils.isFoOrPo()
        // FO/PO also count presbyopia found in Cataract Screening. SK does not.
        val presbyopiaCataractCount = if (isFoOrPo) entity.presbyopiaCataractCount else 0
        return listOf(
            // Eye Care visits plus NCD visits with an eye screening (see docs/dashboard_kpi_calculation.md).
            dashboardCard(
                DashboardConstants.CARD_TOTAL_EYE_SCREENING,
                R.string.dashboard_total_eye_screening,
                entity.eyeCareCount + entity.ncdEyeScreeningCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_TOTAL_PRESBYOPIA_POSITIVE,
                if (isFoOrPo) {
                    R.string.dashboard_presbyopia_positive
                } else {
                    R.string.dashboard_total_presbyopia_positive
                },
                entity.presbyopiaNcdCount + entity.presbyopiaEyeCareCount + presbyopiaCataractCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_PRESBYOPIA_POSITIVE_NCD,
                R.string.dashboard_presbyopia_positive_ncd,
                entity.presbyopiaNcdCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_PRESBYOPIA_POSITIVE_EYE_CARE_ONLY,
                R.string.dashboard_presbyopia_positive_eye_care_only,
                entity.presbyopiaEyeCareCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_GLASSES_SOLD,
                if (isFoOrPo) {
                    R.string.dashboard_glasses_sold
                } else {
                    R.string.dashboard_total_glass_sold
                },
                entity.glassesSoldCustomStatusCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_CATARACT_SCREENING,
                R.string.dashboard_cataract_screening,
                entity.cataractCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_CATARACT_IDENTIFIED,
                R.string.dashboard_cataract_identified,
                entity.cataractIdentifiedCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_NCD_IN_CATARACT_CAMP,
                R.string.dashboard_ncd_in_cataract_camp,
                entity.ncdServicesInCataractCampCount,
            ),
            dashboardCard(
                DashboardConstants.CARD_REFERRED_FOR_OPERATION,
                R.string.dashboard_referred_for_operation,
                entity.patientsReferredForOperationCount,
            ),
        )
    }

    private fun cdCards(entity: NCDUserDashboardResponse): List<DashboardCardItem> =
        listOf(
            dashboardCard(
                DashboardConstants.CARD_OTHER_SERVICES,
                R.string.dashboard_cd_services,
                entity.otherServicesCount,
            ),
        )

    /**
     * The SK's or CHCP's own calls in the date range; see "Tele Support" in `docs/dashboard_kpi_calculation.md`.
     */
    private fun teleSupportCards(entity: NCDUserDashboardResponse): List<DashboardCardItem> =
        listOf(
            dashboardCard(
                DashboardConstants.CARD_TELE_TOTAL_CALLS,
                R.string.dashboard_tele_total_calls,
                entity.teleTotalCalls,
            ),
            dashboardCard(
                DashboardConstants.CARD_TELE_SUCCESSFUL_CALLS,
                R.string.dashboard_tele_successful_calls,
                entity.teleSuccessfulCalls,
            ),
            dashboardCard(
                DashboardConstants.CARD_TELE_UNSUCCESSFUL_CALLS,
                R.string.dashboard_tele_unsuccessful_calls,
                entity.teleUnsuccessfulCalls,
            ),
            dashboardCard(
                DashboardConstants.CARD_TELE_AVG_CALL_DURATION,
                R.string.dashboard_tele_avg_call_duration,
                0,
            ).copy(count = formatCallDuration(entity.teleAvgSuccessfulCallMinutes)),
            dashboardCard(
                DashboardConstants.CARD_TELE_TOTAL_L2C,
                R.string.dashboard_tele_total_l2c,
                entity.teleL2cCount,
            ),
        )

    /**
     * Formats a duration in minutes as mm:ss, rounded to the nearest second; 00:00 when null.
     */
    private fun formatCallDuration(minutes: Double?): String {
        val totalSeconds = ((minutes ?: 0.0) * SECONDS_PER_MINUTE).roundToInt()
        return String.format(Locale.ENGLISH, "%02d:%02d", totalSeconds / SECONDS_PER_MINUTE, totalSeconds % SECONDS_PER_MINUTE)
    }

    private fun dashboardCard(
        key: String,
        titleRes: Int,
        count: Int,
    ): DashboardCardItem =
        DashboardCardItem(
            key,
            getString(titleRes),
            // FO counts stay Int here, then become card text.
            count.toString(),
        )

    private fun displayDashboardCards(
        customize: Boolean,
        rows: List<DashboardRow>,
    ) {
        binding.dashboardCards.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                dashboardCardList(
                    rows = rows,
                    showPlaceholderCount = customize,
                )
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
        private const val SECONDS_PER_MINUTE = 60

        fun newInstance(): DashboardFragment = DashboardFragment()
    }
}
