package com.mdtlabs.ncd.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.FragmentHomeScreenBinding
import com.mdtlabs.ncd.db.tables.MenuEntity
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.UIConstants
import com.mdtlabs.ncd.ui.assessment.AssessmentActivity
import com.mdtlabs.ncd.ui.home.adapter.ActivitiesAdapter
import com.mdtlabs.ncd.ui.medicalreview.SearchPatientActivity
import com.mdtlabs.ncd.ui.screening.GeneralDetailsActivity
import com.mdtlabs.ncd.ui.screening.TermsAndConditionActivity


class HomeScreenFragment : BaseFragment(), MenuSelectionListener {

    lateinit var binding: FragmentHomeScreenBinding

    private val viewModel: HomeViewModel by activityViewModels()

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
        initializeHomeViews()
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.menuList.observe(viewLifecycleOwner, { resourceState ->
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
        })
    }

    /**
     * method to initialize home view toolbar and views
     */
    private fun initializeHomeViews() {
        SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
            siteEntity.apply {
                role?.let { role ->
                    fetchUserMenuList(role)
                }
            }
        }
    }

    private fun setAdapterViews(menuList: List<MenuEntity>) {
        val layoutManager = FlexboxLayoutManager(context)
        layoutManager.flexDirection = FlexDirection.ROW
        layoutManager.justifyContent = JustifyContent.FLEX_START
        binding.rvActivitiesList.layoutManager = layoutManager
        binding.rvActivitiesList.adapter = ActivitiesAdapter(menuList, this)
    }

    override fun onMenuSelected(name: String) {
        handleMenuSelection(name)
    }

    private fun handleMenuSelection(name: String) {
        when (name) {
            UIConstants.screeningUniqueID -> {
                startActivity(Intent(requireContext(), GeneralDetailsActivity::class.java))
            }
            UIConstants.enrollmentUniqueID -> {
                val intent = Intent(requireContext(), TermsAndConditionActivity::class.java)
                intent.putExtra(IntentConstants.IntentEnrollment, true)
                startActivity(intent)
            }
            UIConstants.AssessmentUniqueID -> {
                val intent = Intent(requireContext(), AssessmentActivity::class.java)
                startActivity(intent)
            }
            UIConstants.MedicalReviewUniqueID -> {
                startActivity(Intent(requireContext(), SearchPatientActivity::class.java))
            }
        }
    }

    private fun fetchUserMenuList(roleName: String) {
        viewModel.getUserMenuListByRole(roleName)
    }
}