package com.mdtlabs.ncd.ui.boarding

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.ActivityResourceLoadingScreenBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.boarding.listener.SiteSelectionListener
import com.mdtlabs.ncd.ui.boarding.viewmodel.ResourceLoadingViewModel
import com.mdtlabs.ncd.ui.home.HomeScreenActivity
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
    }

    private fun attachObserver() {
        viewModel.metaDataComplete.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                }
                ResourceState.SUCCESS -> {
                    viewModel.getSiteList(true)
                }
                ResourceState.ERROR -> {
                }
            }
        })

        viewModel.siteListLiveData.observe(this, { resourceState ->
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

                }
            }
        })

        viewModel.siteStoredLiveData.observe(this, { status ->
            if (status) {
                chooseSiteDialogueFragment?.dismiss()
                showDashBoard()
            } else {
                showSiteError()
            }
        })
    }

    private fun handleSiteList(siteList: List<SiteEntity>) {
        when {
            siteList.size > 1 -> {
                chooseSiteDialogueFragment = ChooseSiteDialogueFragment.newInstance(
                    ArrayList(siteList),
                    listener = this
                )
                chooseSiteDialogueFragment?.show(supportFragmentManager, ChooseSiteDialogueFragment.TAG)
            }
            siteList.isNotEmpty() -> {
                viewModel.storeSelectedEntity(siteList[0])
            }
            else -> {
                showSiteError()
            }
        }
    }

    private fun showSiteError() {
        showErrorDialogue(getString(R.string.no_sites_associated)) {
            finish()
        }
    }

    private fun showDashBoard() {
        startAsNewActivity(
            Intent(
                this@ResourceLoadingScreen,
                HomeScreenActivity::class.java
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