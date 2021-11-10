package com.mdtlabs.ncd.ui.home

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.Observer
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityHomeScreenBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.boarding.ChooseSiteDialogueFragment
import com.mdtlabs.ncd.ui.boarding.listener.SiteSelectionListener
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeScreenActivity : BaseActivity(), View.OnClickListener, SiteSelectionListener {

    lateinit var binding: ActivityHomeScreenBinding

    private val viewModel: HomeViewModel by viewModels()

    var chooseSiteDialogueFragment: ChooseSiteDialogueFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeScreenBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        initializeHomeViews()
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.siteListLiveData.observe(this, Observer { resourceState ->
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
        viewModel.siteStoredLiveData.observe(this, Observer { status ->
            if (status) {
                chooseSiteDialogueFragment?.dismiss()
                applyUserData()
            } else {
                showSiteError()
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
        viewModel.getSiteList()
        binding.ivProfile.setOnClickListener(this)
    }

    private fun applyUserData() {
        SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
            siteEntity.apply {
                binding.tvTitle.text = name
                binding.tvRole.text = "-"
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


}