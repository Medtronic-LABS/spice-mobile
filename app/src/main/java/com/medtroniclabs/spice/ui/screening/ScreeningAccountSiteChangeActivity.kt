package com.medtroniclabs.spice.ui.screening

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.IntentConstants.INTENT_ID
import com.medtroniclabs.spice.common.IntentConstants.INTENT_SPINNER_SELECTED_ITEM
import com.medtroniclabs.spice.common.IntentConstants.IntentSelectedSite
import com.medtroniclabs.spice.databinding.ActivityScreeningAccountSiteChangeBinding
import com.medtroniclabs.spice.db.tables.SiteEntity
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.screening.adapter.ScreeningAccountSiteAdapter
import com.medtroniclabs.spice.ui.screening.listener.SiteChangeListener
import com.medtroniclabs.spice.ui.screening.viewmodel.ScreeningAccountSiteViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ScreeningAccountSiteChangeActivity : BaseActivity(),SiteChangeListener {

    lateinit var binding: ActivityScreeningAccountSiteChangeBinding

    private val viewModel: ScreeningAccountSiteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScreeningAccountSiteChangeBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.choose_site))
        getIntentValues()
        initializeView()
        attachObserver()
    }

    private fun getIntentValues() {
        viewModel.SelectedSite = intent.getStringExtra(IntentSelectedSite)
    }

    private fun initializeView() {
        binding.rvAccountSiteList.layoutManager =
            LinearLayoutManager(binding.rvAccountSiteList.context)
        binding.rvAccountSiteList.itemAnimator = DefaultItemAnimator()
        binding.rvAccountSiteList.adapter = ScreeningAccountSiteAdapter(ArrayList(),this,viewModel.SelectedSite)
    }

    private fun attachObserver() {
        viewModel.accountSiteListLiveData.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        handleSuccess(it)
                    }
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.LOADING -> {
                    showLoading()
                }
            }
        })
    }

    private fun handleSuccess(data: ArrayList<SiteEntity>) {
        binding.rvAccountSiteList.adapter = ScreeningAccountSiteAdapter(
            data,
            this,
            viewModel.SelectedSite
        )
    }

    override fun onSiteChange(siteEntity: SiteEntity) {
        val intent = Intent()
        intent.putExtra(INTENT_SPINNER_SELECTED_ITEM, siteEntity)
        intent.putExtra(INTENT_ID, IntentConstants.IntentSiteChangeValue)
        setResult(Activity.RESULT_OK, intent)
        finish()
    }
}