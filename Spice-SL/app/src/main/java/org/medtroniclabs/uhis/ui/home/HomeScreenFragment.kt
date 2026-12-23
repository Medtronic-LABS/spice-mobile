package org.medtroniclabs.uhis.ui.home

import android.content.Intent
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.WORKER_UNIQUE_NAME
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DateUtils.DATE_TIME_DISPLAY_FORMAT
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.model.PatientFilterByDivisionDistrictUpazila
import org.medtroniclabs.uhis.databinding.FragmentHomeScreenBinding
import org.medtroniclabs.uhis.db.entity.MenuEntity
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.dashboard.NCDDashboardViewActivity
import org.medtroniclabs.uhis.ui.followup.FollowUpMyPatientActivity
import org.medtroniclabs.uhis.ui.home.adapter.DashboardMenuItemsAdapter
import org.medtroniclabs.uhis.ui.home.viewmodel.TeleSupportLocationViewModel
import org.medtroniclabs.uhis.ui.household.HouseholdSearchActivity
import org.medtroniclabs.uhis.ui.landing.viewmodel.LandingViewModel
import org.medtroniclabs.uhis.ui.membersearch.MemberSearchActivity
import org.medtroniclabs.uhis.ui.patient.AdvancedSearchActivity
import org.medtroniclabs.uhis.ui.patient.OnlineDashboardActivity
import org.medtroniclabs.uhis.ui.patient.UIConstants
import org.medtroniclabs.uhis.ui.services.ServicesActivity
import org.medtroniclabs.uhis.ui.theme.SpiceTheme

@AndroidEntryPoint
class HomeScreenFragment : BaseFragment<FragmentHomeScreenBinding>(), MenuSelectionListener {
    private val viewModel: LandingViewModel by activityViewModels()
    private val teleSupportLocationViewModel: TeleSupportLocationViewModel by viewModels()

    companion object {
        const val TAG = "HomeScreenFragment"

        fun newInstance(): HomeScreenFragment = HomeScreenFragment()
    }

    /** Tracks whether background sync is running so last-sync UI can stay hidden with the landing banner. */
    private var isBackgroundSyncRunning: Boolean = false

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentHomeScreenBinding = FragmentHomeScreenBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        if (CommonUtils.isHealthEducator() || CommonUtils.isTeleCounselor()) {
            initTeleSupportLocationPrompt()
        }
        attachObservers()
        // Last-sync status is for offline roles only (CHW/SK, FO/PO, CHCP).
        if (CommonUtils.offlineUsers()) {
            observeBackgroundSyncStatus()
        }
        viewModel.getMenus()
    }

    override fun onResume() {
        super.onResume()
        if (CommonUtils.offlineUsers()) {
            bindLastSyncedStatus()
        }
        isDeeplink(arguments?.getBoolean(DefinedParams.IS_DEEP_LINK, false))
    }

    private fun attachObservers() {
        viewModel.menuListLiveData.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    (activity as BaseActivity).showLoading()
                }

                ResourceState.SUCCESS -> {
                    (activity as BaseActivity).hideLoading()
                    resourceState.data?.let {
                        setAdapterViews(it)
                    }
                }

                ResourceState.ERROR -> {
                    (activity as BaseActivity).hideLoading()
                }
            }
        }
    }

    /**
     * Hide last-sync UI while the existing landing sync banner is showing.
     */
    private fun observeBackgroundSyncStatus() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                WorkManager
                    .getInstance(requireContext())
                    .getWorkInfosForUniqueWorkFlow(WORKER_UNIQUE_NAME)
                    .collect { workInfos ->
                        isBackgroundSyncRunning =
                            workInfos.isNotEmpty() && workInfos[0].state == WorkInfo.State.RUNNING
                        if (isBackgroundSyncRunning) {
                            binding.tvLastSynced.gone()
                        } else {
                            bindLastSyncedStatus()
                        }
                    }
            }
        }
    }

    /**
     * Shows last successful sync (same pref/format as dashboard and offline sync).
     * Callers gate on [CommonUtils.offlineUsers] so Nurse/HE/TC never reach here.
     * Warns only after a first sync older than [R.integer.last_sync_stale_threshold_ms]
     * (flavor-specific via resource overrides).
     * Hidden while the background sync worker is running (landing banner covers that state).
     */
    private fun bindLastSyncedStatus() {
        if (isBackgroundSyncRunning) {
            binding.tvLastSynced.gone()
            return
        }

        val lastSyncedRaw =
            SecuredPreference.getString(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name)
        val lastSyncedMillis = DateUtils.convertToTimestamp(lastSyncedRaw)
        val formattedDateTime =
            lastSyncedMillis
                ?.let { DateUtils.formatDateToDisplayFormat(it, DATE_TIME_DISPLAY_FORMAT) }
                ?: "--"
        val label = getString(R.string.last_synced_at) + formattedDateTime

        // No warning until there has been at least one successful sync.
        val showWarning =
            lastSyncedMillis != null &&
                (System.currentTimeMillis() - lastSyncedMillis) >=
                resources.getInteger(R.integer.last_sync_stale_threshold_ms).toLong()

        binding.tvLastSynced.apply {
            text = if (showWarning) {
                buildLastSyncedTextWithWarning(label)
            } else {
                label
            }
            visible()
        }
    }

    /**
     * Builds last-sync label plus stale warning on one TextView (warning in error color).
     */
    private fun buildLastSyncedTextWithWarning(lastSyncedLabel: String): CharSequence {
        val warning = getString(R.string.last_sync_stale_warning)
        return SpannableStringBuilder()
            .append(lastSyncedLabel)
            .append('\n')
            .append(
                warning,
                ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.a_red_error)),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
    }

    private fun setAdapterViews(menuEntity: List<MenuEntity>) {
        if (CommonUtils.checkIsTablet(requireContext())) {
            val layoutManager = FlexboxLayoutManager(context)
            layoutManager.flexDirection = FlexDirection.ROW
            layoutManager.justifyContent = JustifyContent.CENTER
            binding.rvActivitiesList.layoutManager = layoutManager
        } else {
            val layoutManager = GridLayoutManager(context, 2)
            binding.rvActivitiesList.layoutManager = layoutManager
        }
        binding.rvActivitiesList.adapter = DashboardMenuItemsAdapter(menuEntity, this)
    }

    override fun onMenuSelected(
        menuId: String,
        subModule: String?,
    ) {
        viewModel.setAnalyticsData(
            eventName = AnalyticsDefinedParams.HOME_MENU_ITEM_TRIGGERED,
            additionalParams = mapOf(
                AnalyticsDefinedParams.SELECTED_MENU_ID to menuId,
            ),
        )
        when (menuId) {
            MenuConstants.HOUSEHOLD_MENU_ID -> {
                startActivity(Intent(requireContext(), HouseholdSearchActivity::class.java))
            }

            MenuConstants.REGISTRATION, MenuConstants.CONFIRM_DIAGNOSIS -> {
                withNetworkAvailability(online = {
                    val bundle = Bundle().apply {
                        putString(DefinedParams.ORIGIN, MenuConstants.ENROLLMENT.lowercase())
                    }
                    val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                    intent.putExtras(bundle)
                    startActivity(intent)
                })
            }

            MenuConstants.DISPENSE -> {
                val bundle = Bundle().apply {
                    putString(DefinedParams.ORIGIN, MenuConstants.DISPENSE.lowercase())
                }
                val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                intent.putExtras(bundle)
                startActivity(intent)
            }

            MenuConstants.MY_PATIENTS_MENU_ID -> {
                if (CommonUtils.isFoOrPo() || CommonUtils.isCHCP()) {
                    startActivity(Intent(requireContext(), MemberSearchActivity::class.java))
                } else if (CommonUtils.isNurse()) {
                    val bundle = Bundle().apply {
                        putString(DefinedParams.ORIGIN, MenuConstants.MY_PATIENTS_MENU_ID.lowercase())
                    }
                    val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                    intent.putExtras(bundle)
                    withNetworkAvailability(online = {
                        startActivity(intent)
                    })
                } else {
                    val bundle = Bundle().apply {
                        putString(DefinedParams.ORIGIN, MenuConstants.MY_PATIENTS_MENU_ID)
                    }
                    val intent = Intent(
                        requireContext(),
                        FollowUpMyPatientActivity::class.java,
                    )

                    intent.putExtras(bundle)
                    startActivity(intent)
                }
            }

            MenuConstants.DASHBOARD -> {
                // Nurse, HE, and TC open Online Dashboard. Other roles keep NCD Dashboard.
                when {
                    CommonUtils.isNURSE() ||
                        CommonUtils.isHealthEducator() ||
                        CommonUtils.isTeleCounselor() -> {
                        openOnlineDashboard()
                    }

                    else -> {
                        val intent = Intent(requireContext(), NCDDashboardViewActivity::class.java)
                        startActivity(intent)
                    }
                }
            }

            MenuConstants.FOLLOW_UP -> {
                val intent = Intent(requireContext(), FollowUpMyPatientActivity::class.java)
                startActivity(intent)
            }

            MenuConstants.SERVICE_RECIPIENT -> {
                startActivity(Intent(requireContext(), ServicesActivity::class.java))
            }

            MenuConstants.TELE_SUPPORT -> {
                if (CommonUtils.isCHCP()) {
                    startActivity(
                        Intent(
                            requireContext(),
                            FollowUpMyPatientActivity::class.java,
                        ),
                    )
                } else {
                    withNetworkAvailability(online = {
                        if (CommonUtils.isHealthEducator() || CommonUtils.isTeleCounselor()) {
                            showTeleSupportLocationDialog()
                        } else {
                            openTeleSupport()
                        }
                    })
                }
            }
        }
    }

    /**
     * Opens Online Dashboard for Nurse, HE, and TC.
     * Needs network. Offline tap shows the no-network dialog.
     * HE and TC do not pick location here. Location is chosen later in Filter.
     */
    private fun openOnlineDashboard() {
        if (connectivityManager.isNetworkAvailable()) {
            startActivity(Intent(requireContext(), OnlineDashboardActivity::class.java))
        } else {
            (activity as BaseActivity?)?.showErrorDialogue(
                getString(R.string.title_no_network),
                getString(R.string.message_no_network),
                isNegativeButtonNeed = false,
            ) { _ -> }
        }
    }

    /**
     * Health Educators and Tele-counselors must choose a location before Tele Support opens.
     * The list screen is launched from the prompt's Proceed action, never directly.
     */
    private fun showTeleSupportLocationDialog() {
        teleSupportLocationViewModel.show(isTeleCounselor = CommonUtils.isTeleCounselor())
    }

    /**
     * Hosts the Compose location prompt. The view is empty until the prompt is shown, because
     * the dialog itself renders in its own window.
     */
    private fun initTeleSupportLocationPrompt() {
        binding.teleSupportLocationPrompt.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SpiceTheme {
                    val state by teleSupportLocationViewModel.state.collectAsStateWithLifecycle()
                    if (state.isVisible) {
                        TeleSupportLocationDialog(
                            state = state,
                            onDivisionSelected = teleSupportLocationViewModel::onDivisionSelected,
                            onDistrictSelected = teleSupportLocationViewModel::onDistrictSelected,
                            onUpazilaSelected = teleSupportLocationViewModel::onUpazilaSelected,
                            onProceed = { onTeleSupportLocationConfirmed() },
                            onDismiss = teleSupportLocationViewModel::dismiss,
                        )
                    }
                }
            }
        }
    }

    private fun onTeleSupportLocationConfirmed() {
        teleSupportLocationViewModel.confirm()?.let { location ->
            openTeleSupport(location)
        }
    }

    /**
     * Opens the Tele Support list. The location filter is passed only for roles that pick one first.
     */
    private fun openTeleSupport(location: PatientFilterByDivisionDistrictUpazila? = null) {
        val bundle = Bundle().apply {
            putString(DefinedParams.ORIGIN, UIConstants.FOLLOW_UP)
            location?.let { putParcelable(DefinedParams.TELE_SUPPORT_LOCATION, it) }
        }
        val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
        intent.putExtras(bundle)
        startActivity(intent)
    }

    // Deeplink  redirecting to Search Patient
    private fun isDeeplink(isDeepLink: Boolean?) {
        if (isDeepLink == true) {
            val bundle = Bundle().apply {
                putString(DefinedParams.ORIGIN, MenuConstants.MY_PATIENTS_MENU_ID)
            }
            val intent = Intent(
                requireContext(),
                FollowUpMyPatientActivity::class.java,
            )

            intent.putExtras(bundle)
            startActivity(intent)
        }
    }

    override fun getUserJourney(): String = AnalyticsDefinedParams.HOME_SCREEN
}
