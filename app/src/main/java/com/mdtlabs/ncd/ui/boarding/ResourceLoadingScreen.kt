package com.mdtlabs.ncd.ui.boarding

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityResourceLoadingScreenBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.RoleConstant
import com.mdtlabs.ncd.ui.boarding.listener.SiteSelectionListener
import com.mdtlabs.ncd.ui.boarding.viewmodel.ResourceLoadingViewModel
import com.mdtlabs.ncd.ui.landing.LandingActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ResourceLoadingScreen : BaseActivity(), SiteSelectionListener {

    private lateinit var binding: ActivityResourceLoadingScreenBinding

    private val viewModel: ResourceLoadingViewModel by viewModels()

    private var chooseSiteDialogueFragment: ChooseSiteDialogueFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResourceLoadingScreenBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        attachObserver()
        setViewListener()
    }

    private fun setViewListener() {
        binding.actionButton.setOnClickListener {
            viewModel.getMetaDataInformation()
        }
    }

    private fun attachObserver() {
        viewModel.metaDataComplete.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                }
                ResourceState.SUCCESS -> {
                    viewModel.getSiteList(true)
                }
                ResourceState.ERROR -> {
                    binding.actionButton.visibility = View.VISIBLE
                }
            }
        }

        viewModel.medicalReviewStaticDataResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {

                }
                ResourceState.SUCCESS -> {
                    showDashBoard()
                }
                ResourceState.ERROR -> {
                    binding.actionButton.visibility = View.VISIBLE
                }
            }
        }

        viewModel.siteListLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {

                }
                ResourceState.SUCCESS -> {
                    resourceState.data?.let { siteList ->
                        when {
                            siteList.isNotEmpty() -> {
                                handleSiteList(siteList)
                            }
                            else -> {
                                showSiteError()
                            }
                        }
                    } ?: kotlin.run {
                        showSiteError()
                    }
                }
                ResourceState.ERROR -> {
                    binding.actionButton.visibility = View.VISIBLE
                }
            }
        }

        viewModel.siteStoredLiveData.observe(this) { status ->
            if (status) {
                chooseSiteDialogueFragment?.dismiss()
                if (hasProviderRole()) {
                    viewModel.getMedicalReviewStaticData()
                } else {
                    showDashBoard()
                }
            } else {
                showSiteError()
            }
        }
    }

    private fun hasProviderRole(): Boolean {
        val list = viewModel.siteListLiveData.value?.data
        if (list != null && list.isNotEmpty()) {
            val filteredList = list.filter { it.role == RoleConstant.PROVIDER || it.role == RoleConstant.PHYSICIAN_PRESCRIBER}
            if (filteredList.isNotEmpty()) {
                return true
            }
        }
        return false
    }

    private fun handleSiteList(siteList: List<SiteEntity>) {
        val siteFilteredList = siteList.filter { it.isDefault }
        if (siteFilteredList.isNotEmpty()) {
            viewModel.storeSelectedEntity(siteFilteredList[0])
        } else {
            showSiteError()
        }
    }

    private fun showSiteError() {
        showErrorDialogue(getString(R.string.no_sites_associated)) {
            finish()
        }
    }

    private fun showDashBoard() {
        SecuredPreference.putBoolean(
            SecuredPreference.EnvironmentKey.ISLOGGEDIN.name,
            true
        )
        startAsNewActivity(
            Intent(
                this@ResourceLoadingScreen,
                LandingActivity::class.java
            )
        )
    }

    override fun onSiteSelected(siteEntity: SiteEntity) {
        viewModel.storeSelectedEntity(siteEntity)
    }

    override fun onCancelButtonSelected() {
        finish()
    }


}