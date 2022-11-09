package com.medtroniclabs.spice.ui.home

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
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.databinding.FragmentHomeScreenBinding
import com.medtroniclabs.spice.db.tables.MenuEntity
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.*
import com.medtroniclabs.spice.ui.home.adapter.ActivitiesAdapter
import com.medtroniclabs.spice.ui.landing.LandingViewModel
import com.medtroniclabs.spice.ui.medicalreview.SearchPatientPortraitActivity
import com.medtroniclabs.spice.ui.screening.GeneralDetailsActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.medtroniclabs.spice.ui.RoleConstant


@AndroidEntryPoint
class HomeScreenFragment : BaseFragment(), MenuSelectionListener {

    lateinit var binding: FragmentHomeScreenBinding

    private val viewModel: LandingViewModel by activityViewModels()

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentHomeScreenBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.menuList.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        setAdapterViews(it)
                    }
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
            }
        }
    }

    private fun setAdapterViews(menuList: List<MenuEntity>) {
        if (CommonUtils.checkIsTablet(requireContext())) {
            val layoutManager = FlexboxLayoutManager(context)
            layoutManager.flexDirection = FlexDirection.ROW
            layoutManager.justifyContent = JustifyContent.CENTER
            binding.rvActivitiesList.layoutManager = layoutManager
        } else {
            val layoutManager = GridLayoutManager(context, 2)
            binding.rvActivitiesList.layoutManager = layoutManager
        }

        binding.rvActivitiesList.adapter = ActivitiesAdapter(menuList, this)
    }

    override fun onMenuSelected(name: String) {
        when {
            connectivityManager.isNetworkAvailable() -> {
                handleMenuSelection(name)
            }
            name == UIConstants.screeningUniqueID -> {
                handleMenuSelection(name)
            }
            else -> {
                (activity as BaseActivity).showErrorDialogue(
                    getString(R.string.error),
                    getString(R.string.no_internet_error),
                    isNegativeButtonNeed = false
                ) {}
            }
        }
    }

    private fun handleMenuSelection(name: String) {
        when (name) {
            UIConstants.screeningUniqueID -> {
                startActivity(Intent(requireContext(), GeneralDetailsActivity::class.java))
            }
            UIConstants.enrollmentUniqueID -> {
                val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                intent.putExtra(DefinedParams.Site_Based_Search, false)
                intent.putExtra(DefinedParams.IsFromEnrollment, true)
                intent.putExtra(DefinedParams.Origin, DefinedParams.Enrolment)
                startActivity(intent)
            }
            UIConstants.AssessmentUniqueID -> {
                val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                intent.putExtra(DefinedParams.Site_Based_Search, false)
                intent.putExtra(DefinedParams.Origin, DefinedParams.Assessment)
                intent.putExtra(DefinedParams.fromAssessment,true)
                startActivity(intent)
            }
            UIConstants.MedicalReviewUniqueID -> {
                logFirebaseEvent(FirebaseEventConstants.mr_menu)
                val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                intent.putExtra(DefinedParams.Origin, DefinedParams.MedicalReview)
                intent.putExtra(IntentConstants.IntentCvdRiskScore, -1)
                startActivity(intent)
            }
            UIConstants.PrescriptionUniqueID -> {
                val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                intent.putExtra(DefinedParams.Origin, DefinedParams.Refill)
                intent.putExtra(IntentConstants.IntentCvdRiskScore, -1)
                startActivity(intent)
            }
            UIConstants.myPatientsUniqueID -> {
                when (SecuredPreference.getSelectedSiteEntity()?.role) {
                    RoleConstant.HRIO -> {
                        val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                        intent.putExtra(DefinedParams.Origin, DefinedParams.PatientEdit)
                        intent.putExtra(IntentConstants.IntentCvdRiskScore, -1)
                        startActivity(intent)
                    }
                    RoleConstant.NURSE -> {
                        val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                        intent.putExtra(DefinedParams.Origin, DefinedParams.Patients)
                        intent.putExtra(IntentConstants.IntentCvdRiskScore, -1)
                        startActivity(intent)
                    }
                    else -> {
                        logFirebaseEvent(FirebaseEventConstants.mp_menu)
                        val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                        intent.putExtra(IntentConstants.IntentCvdRiskScore, -1)
                        intent.putExtra(IntentConstants.ISREDRISKPATIENT, -1)
                        intent.putExtra(IntentConstants.IntentNextMedicalReviewDate, 1)
                        intent.putExtra(DefinedParams.Origin, DefinedParams.Patients)
                        startActivity(intent)
                    }
                }
            }
            UIConstants.investigation -> {
                val intent = Intent(requireContext(), SearchPatientPortraitActivity::class.java)
                intent.putExtra(IntentConstants.IntentCvdRiskScore, -1)
                intent.putExtra(IntentConstants.homeMenuID, UIConstants.investigation)
                intent.putExtra(DefinedParams.Origin, UIConstants.investigation)
                startActivity(intent)
            }
            UIConstants.lifestyle -> {
                val intent = Intent(requireContext(), AdvancedSearchActivity::class.java)
                intent.putExtra(DefinedParams.Origin, DefinedParams.LifeStyle)
                intent.putExtra(IntentConstants.IntentCvdRiskScore, -1)
                startActivity(intent)
            }
        }
    }
}