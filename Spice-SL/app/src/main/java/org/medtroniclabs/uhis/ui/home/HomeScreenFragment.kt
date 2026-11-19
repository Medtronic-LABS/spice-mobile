package org.medtroniclabs.uhis.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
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
import org.medtroniclabs.uhis.ui.patient.NurseDashboardActivity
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
        viewModel.getMenus()
    }

    override fun onResume() {
        super.onResume()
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
                if (CommonUtils.isNURSE()) {
                    if (connectivityManager.isNetworkAvailable()) {
                        val intent = Intent(requireContext(), NurseDashboardActivity::class.java)
                        startActivity(intent)
                    } else {
                        (activity as BaseActivity?)?.showErrorDialogue(
                            getString(R.string.title_no_network),
                            getString(R.string.message_no_network),
                            isNegativeButtonNeed = false,
                        ) { _ -> }
                    }
                } else {
                    val intent = Intent(requireContext(), NCDDashboardViewActivity::class.java)
                    startActivity(intent)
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
