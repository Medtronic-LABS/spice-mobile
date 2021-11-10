package com.mdtlabs.ncd.ui.boarding

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.lifecycle.Observer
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

    var chooseSiteDialogueFragment: ChooseSiteDialogueFragment? = null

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

        viewModel.siteStoredLiveData.observe(this, Observer { status ->
            if (status) {
                chooseSiteDialogueFragment?.dismiss()
                showDashBoard()
            } else {
                showSiteError()
            }
        })
    }

    private fun handleSiteList(siteList: List<SiteEntity>) {
        if (siteList.isNotEmpty()) {
            chooseSiteDialogueFragment = ChooseSiteDialogueFragment.newInstance(
                ArrayList(siteList),
                listener = this
            )
            chooseSiteDialogueFragment?.show(supportFragmentManager, ChooseSiteDialogueFragment.TAG)
        } else {
            viewModel.storeSelectedEntity(siteList[0])
        }
    }

    private fun showSiteError() {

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


}