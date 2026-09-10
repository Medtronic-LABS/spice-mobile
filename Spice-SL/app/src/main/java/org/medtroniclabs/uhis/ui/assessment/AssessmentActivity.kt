package org.medtroniclabs.uhis.ui.assessment

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.showToast
import org.medtroniclabs.uhis.appextensions.startBackgroundOfflineSync
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.SpiceLocationManager
import org.medtroniclabs.uhis.databinding.ActivityAssessmentBinding
import org.medtroniclabs.uhis.formgeneration.extension.capitalizeFirstChar
import org.medtroniclabs.uhis.mappingkey.Screening
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.SignedNumberDialog
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.Summary
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentFamilyPlanningFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentFamilyPlanningSummaryFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentOtherServicesFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentOtherServicesSummaryFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentPregnancyOutcomeFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentPregnancyOutcomeSummaryFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentPregnantWomenRegistrationFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentPregnantWomenRegistrationSummaryFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentRMNCHFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.AssessmentRMNCHSummaryFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.CataractAssessmentFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.CataractAssessmentSummaryFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.EyeCareAssessmentFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.EyeCareAssessmentSummaryFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.NCDAssessmentFragment
import org.medtroniclabs.uhis.ui.assessment.fragment.NCDAssessmentSummaryFragment
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.ANC
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.ChildHoodVisit
import org.medtroniclabs.uhis.ui.assessment.rmnch.RMNCH.PNC
import org.medtroniclabs.uhis.ui.assessment.viewmodel.AssessmentViewModel
import org.medtroniclabs.uhis.ui.followup.FollowUpMyPatientActivity
import org.medtroniclabs.uhis.ui.home.AssessmentToolsActivity
import org.medtroniclabs.uhis.ui.household.HouseholdDefinedParams
import org.medtroniclabs.uhis.ui.household.summary.HouseholdSummaryActivity
import org.medtroniclabs.uhis.ui.landing.LandingActivity
import org.medtroniclabs.uhis.ui.membersearch.MemberSearchActivity
import org.medtroniclabs.uhis.ui.services.ServicesActivity

@AndroidEntryPoint
class AssessmentActivity : BaseActivity() {
    private lateinit var binding: ActivityAssessmentBinding
    private val viewModel: AssessmentViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
        binding = ActivityAssessmentBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            isToolbarVisible = true,
            title = getString(R.string.assessment),
            homeAndBackVisibility = Pair(true, true),
            callback = {
                backNavigation(false)
            },
            callbackHome = {
                backNavigation(true)
            },
        )
        getIntentValue()
        if (isCataractAccessDenied() || isEyeCareAccessDenied()) {
            finish()
            return
        }
        loadFragment()
        attachObservers()
        setListeners()
    }

    private fun setListeners() {
        if (viewModel.isNonProdEnv()) {
            getTitleToolbar().setOnLongClickListener {
                if (viewModel.menuId == MenuConstants.NCD_MENU_ID) {
                    SignedNumberDialog.show(
                        context = this,
                        initialValue = viewModel.assessmentDaysMagnitude,
                        initialHoursValue = viewModel.assessmentHoursMagnitude,
                        initialMinutesValue = viewModel.assessmentMinutesMagnitude,
                        showTimeBreakdownInput = true,
                        onValueEnteredWithTimeBreakdown = { days, hours, minutes ->
                            viewModel.assessmentDaysMagnitude = days
                            viewModel.assessmentHoursMagnitude = hours
                            viewModel.assessmentMinutesMagnitude = minutes
                            showToast("Assessment magnitude : ${days}d ${hours}h ${minutes}m")
                        },
                    )
                } else {
                    SignedNumberDialog.show(this, viewModel.assessmentDaysMagnitude) {
                        viewModel.assessmentDaysMagnitude = it
                        showToast("Assessment days magnitude : ${viewModel.assessmentDaysMagnitude}")
                    }
                }
                true
            }
        }
    }

    private fun isCataractAccessDenied(): Boolean =
        CommonUtils.isCataractMenuId(viewModel.menuId) &&
            !CommonUtils.isCataractWorkflowEnabledForUser()

    private fun isEyeCareAccessDenied(): Boolean =
        CommonUtils.isEyeCareMenuId(viewModel.menuId) &&
            !CommonUtils.isEyeCareWorkflowEnabledForUser()

    private fun getCurrentLocation() {
        val locationManager = SpiceLocationManager(this)
        locationManager.getCurrentLocation {
            viewModel.setCurrentLocation(it)
        }
    }

    private fun backNavigation(isHome: Boolean) {
        val backButtonStatus = getBackButtonStatus()
        if (backButtonStatus.first) {
            showErrorDialogue(
                getString(R.string.alert),
                getString(R.string.exit_reason),
                isNegativeButtonNeed = true,
            ) { isPositive ->
                if (isPositive) {
                    navigationHandling(isHome, backButtonStatus.second)
                }
            }
        } else {
            navigationHandling(isHome, backButtonStatus.second)
        }
    }

    /**
     * First boolean - Changes in page
     * Second boolean - Summary page or not
     */
    private fun getBackButtonStatus(): Pair<Boolean, Boolean> {
        when (val fragment = supportFragmentManager.findFragmentById(R.id.formsFragmentContainer)) {
            is AssessmentRMNCHFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), false)
            }

            is AssessmentRMNCHSummaryFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), true)
            }

            is AssessmentFamilyPlanningFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), false)
            }

            is AssessmentFamilyPlanningSummaryFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), true)
            }

            is AssessmentOtherServicesFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), false)
            }

            is AssessmentOtherServicesSummaryFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), true)
            }

            is AssessmentPregnantWomenRegistrationFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), false)
            }

            is AssessmentPregnantWomenRegistrationSummaryFragment -> {
                return Pair(false, true)
            }

            is AssessmentPregnancyOutcomeFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), false)
            }

            is AssessmentPregnancyOutcomeSummaryFragment -> {
                return Pair(false, true)
            }

            is NCDAssessmentFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), false)
            }

            is EyeCareAssessmentFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), false)
            }

            is CataractAssessmentFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), false)
            }

            is NCDAssessmentSummaryFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), true)
            }

            is EyeCareAssessmentSummaryFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), true)
            }

            is CataractAssessmentSummaryFragment -> {
                return Pair(fragment.getCurrentAnsweredStatus(), true)
            }

            else -> {
                return Pair(false, false)
            }
        }
    }

    private fun navigationHandling(
        isHome: Boolean,
        isFromSummary: Boolean,
    ) {
        if (isFromSummary) {
            // User is leaving from the summary screen without submitting the "other details"
            // step - the assessment itself is already saved (as Draft), so promote it out of
            // Draft here instead of leaving it stuck unsynced.
            viewModel.markCurrentAssessmentReadyToSync()
            startBackgroundOfflineSync()
        }

        if (isHome) {
            viewModel.setAnalyticsData(
                eventName = "${viewModel.eventName} ${AnalyticsDefinedParams.ON_HOME_BUTTON_TRIGGERED}",
                isCompleted = false,
            )
            val intent = Intent(this, LandingActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        } else {
            viewModel.setAnalyticsData(
                eventName = "${viewModel.eventName} ${AnalyticsDefinedParams.BACK_BUTTON_TRIGGERED}",
                isCompleted = false,
            )
            when (supportFragmentManager.findFragmentById(R.id.formsFragmentContainer)) {
                else -> {
                    if (isFromSummary) {
                        finishSuccessFlow()
                    } else {
                        finish()
                    }
                }
            }
        }
    }

    private fun loadSummaryFragment() {
        val bundle = Bundle()
        bundle.putString(MenuConstants.WORKFLOW_NAME, viewModel.workflowName)
        when (viewModel.menuId) {
            MenuConstants.RMNCH_MENU_ID -> {
                setTitle(Summary.capitalizeFirstChar())
                hideBackButton()
                replaceFragmentInId<AssessmentRMNCHSummaryFragment>(
                    binding.formsFragmentContainer.id,
                    bundle = bundle,
                    tag = AssessmentRMNCHSummaryFragment.TAG,
                )
            }

            MenuConstants.NCD_MENU_ID -> {
                setTitle(Summary.capitalizeFirstChar())
                hideBackButton()
                replaceFragmentInId<NCDAssessmentSummaryFragment>(
                    binding.formsFragmentContainer.id,
                    tag = NCDAssessmentSummaryFragment.TAG,
                )
            }

            MenuConstants.FP_MENU_ID -> {
                setTitle(Summary.capitalizeFirstChar())
                hideBackButton()
                replaceFragmentInId<AssessmentFamilyPlanningSummaryFragment>(
                    binding.formsFragmentContainer.id,
                    tag = AssessmentFamilyPlanningSummaryFragment::class.simpleName,
                )
            }

            MenuConstants.PREGNANT_WOMEN_PROFILE -> {
                setTitle(getString(R.string.summary))
                hideBackButton()
                replaceFragmentInId<AssessmentPregnantWomenRegistrationSummaryFragment>(
                    binding.formsFragmentContainer.id,
                    tag = AssessmentPregnantWomenRegistrationSummaryFragment.TAG,
                )
            }

            MenuConstants.PREGNANCY_OUTCOME -> {
                setTitle(Summary.capitalizeFirstChar())
                hideBackButton()
                replaceFragmentInId<AssessmentPregnancyOutcomeSummaryFragment>(
                    binding.formsFragmentContainer.id,
                    tag = AssessmentPregnancyOutcomeSummaryFragment.TAG,
                )
            }

            MenuConstants.EYE_CARE_MENU_ID -> {
                setTitle(Summary.capitalizeFirstChar())
                hideBackButton()
                replaceFragmentInId<EyeCareAssessmentSummaryFragment>(
                    binding.formsFragmentContainer.id,
                    tag = EyeCareAssessmentSummaryFragment.TAG,
                )
            }

            MenuConstants.CATARACT_MENU_ID -> {
                setTitle(Summary.capitalizeFirstChar())
                hideBackButton()
                replaceFragmentInId<CataractAssessmentSummaryFragment>(
                    binding.formsFragmentContainer.id,
                    tag = CataractAssessmentSummaryFragment.TAG,
                )
            }

            MenuConstants.OTHER_SERVICES -> {
                setTitle(Summary.capitalizeFirstChar())
                hideBackButton()
                replaceFragmentInId<AssessmentOtherServicesSummaryFragment>(
                    binding.formsFragmentContainer.id,
                    tag = AssessmentOtherServicesSummaryFragment.TAG,
                )
            }
        }
    }

    private fun loadFragment() {
        val bundle = Bundle()
        bundle.putString(DefinedParams.FhirId, intent.getStringExtra(DefinedParams.FhirId))
        bundle.putString(DefinedParams.ORIGIN, intent.getStringExtra(DefinedParams.ORIGIN))
        bundle.putBoolean(MenuConstants.FOLLOW_UP, intent.getBooleanExtra(MenuConstants.FOLLOW_UP, false))
        when (viewModel.menuId) {
            MenuConstants.RMNCH_MENU_ID -> {
                setTitle(getRMNCHScreenTitle())
                replaceFragmentInId<AssessmentRMNCHFragment>(
                    binding.formsFragmentContainer.id,
                    tag = AssessmentRMNCHFragment.TAG,
                )
            }

            MenuConstants.NCD_MENU_ID -> {
                setTitle(getString(R.string.ncd))
                bundle.putString(Screening.type, MenuConstants.NCD_MENU_ID)
                showLoading()
                replaceFragmentInId<NCDAssessmentFragment>(
                    binding.formsFragmentContainer.id,
                    bundle = bundle,
                    tag = NCDAssessmentFragment.TAG,
                )
            }

            MenuConstants.EYE_CARE_MENU_ID -> {
                setTitle(getString(R.string.eye_care))
                bundle.putString(Screening.type, MenuConstants.EYE_CARE_MENU_ID)
                showLoading()
                replaceFragmentInId<EyeCareAssessmentFragment>(
                    binding.formsFragmentContainer.id,
                    bundle = bundle,
                    tag = EyeCareAssessmentFragment.TAG,
                )
            }

            MenuConstants.CATARACT_MENU_ID -> {
                setTitle(getString(R.string.cataract))
                bundle.putString(Screening.type, MenuConstants.CATARACT_MENU_ID)
                showLoading()
                replaceFragmentInId<CataractAssessmentFragment>(
                    binding.formsFragmentContainer.id,
                    bundle = bundle,
                    tag = CataractAssessmentFragment.TAG,
                )
            }

            MenuConstants.FP_MENU_ID -> {
                setTitle(getString(R.string.family_planning).uppercase())
                replaceFragmentInId<AssessmentFamilyPlanningFragment>(
                    binding.formsFragmentContainer.id,
                    tag = AssessmentFamilyPlanningFragment.TAG,
                )
            }

            MenuConstants.PREGNANT_WOMEN_PROFILE -> {
                setTitle(getString(R.string.pregnant_women_profile))
                replaceFragmentInId<AssessmentPregnantWomenRegistrationFragment>(
                    binding.formsFragmentContainer.id,
                    tag = AssessmentPregnantWomenRegistrationFragment.TAG,
                )
            }

            MenuConstants.PREGNANCY_OUTCOME -> {
                setTitle(getString(R.string.pregnancy_outcome))
                replaceFragmentInId<AssessmentPregnancyOutcomeFragment>(
                    binding.formsFragmentContainer.id,
                    tag = AssessmentPregnancyOutcomeFragment.TAG,
                )
            }

            MenuConstants.OTHER_SERVICES -> {
                setTitle(getString(R.string.other_services))
                replaceFragmentInId<AssessmentOtherServicesFragment>(
                    binding.formsFragmentContainer.id,
                    tag = AssessmentOtherServicesFragment.TAG,
                )
            }
        }
    }

    private fun getRMNCHScreenTitle(): String =
        when (viewModel.workflowName) {
            ANC -> getString(R.string.anc)
            PNC -> getString(R.string.pnc)
            ChildHoodVisit -> getString(R.string.child_health)
            else -> MenuConstants.RMNCH_MENU_ID.uppercase()
        }

    private fun attachObservers() {
        viewModel.assessmentSaveLiveData.observe(this) { resource ->
            when (resource.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }

                ResourceState.SUCCESS -> {
                    hideLoading()
                    resource.data?.let {
                        loadSummaryFragment()
                    }
                }

                ResourceState.ERROR -> {
                    hideLoading()
                }
            }
        }

        viewModel.assessmentUpdateLiveData.observe(this) { resource ->
            when (resource.state) {
                ResourceState.SUCCESS -> {
                    hideLoading()
                    finishSuccessFlow()
                    startBackgroundOfflineSync()
                }

                else -> {}
            }
        }
    }

    fun finishSuccessFlow() {
        val intent = if (viewModel.followUpId != null) {
            Intent(this, FollowUpMyPatientActivity::class.java)
        } else {
            // For pregnant women after click done navigate user to tools screen
            if (viewModel.menuId == MenuConstants.PREGNANT_WOMEN_PROFILE) {
                Intent(this, AssessmentToolsActivity::class.java).apply {
                    putExtra(DefinedParams.HOUSEHOLD_ID, viewModel.selectedHouseholdId)
                    putExtra(DefinedParams.MEMBER_ID, viewModel.selectedHouseholdMemberId)
                    putExtra(DefinedParams.FOLLOW_UP_ID, viewModel.followUpId)
                    putExtra(DefinedParams.DOB, viewModel.selectedMemberDob)
                    putExtra(DefinedParams.FhirId, viewModel.memberFhirId)
                    putExtra(DefinedParams.ORIGIN, this@AssessmentActivity.intent.getStringExtra(DefinedParams.ORIGIN))
                    putExtra(MenuConstants.FOLLOW_UP, this@AssessmentActivity.intent.getBooleanExtra(MenuConstants.FOLLOW_UP, false))
                }
            } else {
                // Check if member is external (householdLocalId is null or householdLocalId is 0)
                val householdLocalId = viewModel.memberDetailsLiveData.value
                    ?.data
                    ?.householdLocalId
                val isExternalMember = householdLocalId == null || householdLocalId == 0L
                if (viewModel.entryPoint == MemberSearchActivity.ENTRY_POINT_MEMBER_SEARCH) {
                    Intent(this, MemberSearchActivity::class.java)
                } else if (viewModel.entryPoint == ServicesActivity.ENTRY_POINT_SERVICES) {
                    Intent(this, ServicesActivity::class.java)
                } else if (isExternalMember) {
                    Intent(this, ServicesActivity::class.java).apply {
                        putExtra(ServicesActivity.IS_EXTERNAL_MEMBER, true)
                    }
                } else {
                    Intent(this, HouseholdSummaryActivity::class.java).apply {
                        putExtra(DefinedParams.householdId, resolveHouseholdIdForSummary())
                        putExtra(HouseholdDefinedParams.IS_FROM_HOUSEHOLD_REGISTRATION, false)
                    }
                }
            }
        }

        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }

    private fun resolveHouseholdIdForSummary(): Long {
        if (viewModel.selectedHouseholdId > 0L) {
            return viewModel.selectedHouseholdId
        }
        return viewModel.memberDetailsLiveData.value
            ?.data
            ?.householdLocalId
            ?.takeIf { it > 0L } ?: -1L
    }

    private fun getIntentValue() {
        viewModel.selectedHouseholdMemberId = intent.getLongExtra(DefinedParams.MEMBER_ID, -1L)
        viewModel.menuId = intent.getStringExtra(DefinedParams.MENU_ID)
        viewModel.workflowName = intent.getStringExtra(MenuConstants.WORKFLOW_NAME)
        viewModel.memberFhirId = intent.getStringExtra(DefinedParams.FhirId)
        viewModel.selectedMemberDob = intent.getStringExtra(DefinedParams.DOB)
        viewModel.selectedHouseholdId = intent.getLongExtra(DefinedParams.HOUSEHOLD_ID, -1L)
        viewModel.entryPoint = intent.getStringExtra(DefinedParams.ENTRY_POINT)
        val followUpId = intent.getLongExtra(DefinedParams.FOLLOW_UP_ID, -1L)
        if (followUpId != -1L) {
            viewModel.followUpId = followUpId
        } else {
            viewModel.followUpId = null
        }
    }

    /**
     * Handled internally by fragments
     */
    override fun getUserJourney(): String? = null

    private val onBackPressedCallback: OnBackPressedCallback =
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                backNavigation(false)
            }
        }

    override fun onResume() {
        super.onResume()
        getCurrentLocation()
    }

    override fun consumeImeInsets() = true
}
