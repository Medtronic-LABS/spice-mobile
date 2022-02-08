package com.mdtlabs.ncd.ui.home

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import com.google.android.flexbox.FlexDirection
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityHomeScreenBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.db.tables.MenuEntity
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.UIConstants
import com.mdtlabs.ncd.ui.boarding.ChooseSiteDialogueFragment
import com.mdtlabs.ncd.ui.boarding.listener.SiteSelectionListener
import com.mdtlabs.ncd.ui.home.adapter.ActivitiesAdapter
import com.mdtlabs.ncd.ui.screening.GeneralDetailsActivity
import com.mdtlabs.ncd.ui.screening.TermsAndConditionActivity
import dagger.hilt.android.AndroidEntryPoint
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import com.mdtlabs.ncd.ui.assessment.AssessmentActivity
import com.mdtlabs.ncd.uploadservice.UploadForegroundService


@AndroidEntryPoint
class HomeScreenActivity : BaseActivity(), View.OnClickListener, SiteSelectionListener,
    MenuSelectionListener {

    lateinit var binding: ActivityHomeScreenBinding

    private val viewModel: HomeViewModel by viewModels()

    private var chooseSiteDialogueFragment: ChooseSiteDialogueFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeScreenBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        initializeHomeViews()
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.siteListLiveData.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { siteList ->
                        when {
                            siteList.isNullOrEmpty() -> {
                                showSiteError()
                            }
                        }
                    } ?: kotlin.run {
                        showSiteError()
                    }
                }
            }
        })
        viewModel.siteStoredLiveData.observe(this, { status ->
            if (status) {
                chooseSiteDialogueFragment?.dismiss()
                applyUserData()
            } else {
                showSiteError()
            }
        })

        viewModel.menuList.observe(this, { resourceState ->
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

    private fun showSiteError() {

    }

    /**
     * method to initialize home view toolbar and views
     */
    private fun initializeHomeViews() {
        applyUserData()
        viewModel.getSiteList(true)
        binding.ivProfile.setOnClickListener(this)
    }

    private fun setAdapterViews(menuList: List<MenuEntity>) {
        val layoutManager = FlexboxLayoutManager(this@HomeScreenActivity)
        layoutManager.flexDirection = FlexDirection.ROW
        layoutManager.justifyContent = JustifyContent.FLEX_START
        binding.rvActivitiesList.layoutManager = layoutManager
        binding.rvActivitiesList.adapter = ActivitiesAdapter(menuList, this)
    }

    private fun applyUserData() {
        SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
            siteEntity.apply {
                binding.tvTitle.text = name
                binding.tvRole.text = roleName ?: getString(R.string.label)
                role?.let { role ->
                    fetchUserMenuList(role)
                }
            }
        }
    }


    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivProfile -> {
                viewModel.siteListLiveData.value?.data?.let {
                    showSiteDialogue(it)
                }
            }
        }
    }

    private fun showSiteDialogue(list: List<SiteEntity>) {
        chooseSiteDialogueFragment = ChooseSiteDialogueFragment.newInstance(
            ArrayList(list),
            SecuredPreference.getSelectedSiteEntity(),
            listener = this
        )
        chooseSiteDialogueFragment?.show(supportFragmentManager, ChooseSiteDialogueFragment.TAG)
    }

    override fun onSiteSelected(siteEntity: SiteEntity) {
        viewModel.storeSelectedEntity(siteEntity)
    }

    override fun onCancelButtonSelected() {

    }

    override fun onMenuSelected(name: String) {
        handleMenuSelection(name)
    }

    private fun handleMenuSelection(name: String) {
        when (name) {
            UIConstants.screeningUniqueID -> {
                startActivity(Intent(this, GeneralDetailsActivity::class.java))
            }
            UIConstants.enrollmentUniqueID -> {
                val intent = Intent(this, TermsAndConditionActivity::class.java)
                intent.putExtra(IntentConstants.IntentEnrollment, true)
                startActivity(intent)
            }
            UIConstants.AssessmentUniqueID -> {
                val intent = Intent(this, AssessmentActivity::class.java)
                startActivity(intent)
            }
        }
    }


    private fun fetchUserMenuList(roleName: String) {
        viewModel.getUserMenuListByRole(roleName)
    }

    override fun onResume() {
        super.onResume()
        callSyncService()
    }

    private fun callSyncService() {
        if (connectivityManager.isNetworkAvailable()){
            val startIntent = Intent(this, UploadForegroundService::class.java).apply {
                UploadForegroundService.ACTION_START
            }
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(startIntent)
            } else {
                // Pre-O behavior.
                startService(startIntent)
            }
        }
    }
}