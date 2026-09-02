package org.medtroniclabs.uhis.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.databinding.FragmentHomeScreenBinding
import org.medtroniclabs.uhis.db.entity.MenuEntity
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.dashboard.NCDDashboardViewActivity
import org.medtroniclabs.uhis.ui.followup.FollowUpMyPatientActivity
import org.medtroniclabs.uhis.ui.home.adapter.DashboardMenuItemsAdapter
import org.medtroniclabs.uhis.ui.household.HouseholdSearchActivity
import org.medtroniclabs.uhis.ui.landing.viewmodel.LandingViewModel
import org.medtroniclabs.uhis.ui.membersearch.MemberSearchActivity
import org.medtroniclabs.uhis.ui.patient.AdvancedSearchActivity
import org.medtroniclabs.uhis.ui.patient.NurseDashboardActivity
import org.medtroniclabs.uhis.ui.patient.UIConstants
import org.medtroniclabs.uhis.ui.services.ServicesActivity

@AndroidEntryPoint
class HomeScreenFragment : BaseFragment(), MenuSelectionListener {
    private var binding by viewBinding<FragmentHomeScreenBinding>()

    private val viewModel: LandingViewModel by activityViewModels()

    companion object {
        const val TAG = "HomeScreenFragment"

        fun newInstance(): HomeScreenFragment = HomeScreenFragment()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentHomeScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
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
                        val bundle = Bundle().apply {
                            putString(DefinedParams.ORIGIN, UIConstants.FOLLOW_UP)
                        }
                        val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                        intent.putExtras(bundle)
                        startActivity(intent)
                    })
                }
            }
        }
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
