package com.mdtlabs.ncd.ui.boarding

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import com.mdtlabs.ncd.databinding.ActivityResourceLoadingScreenBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.boarding.viewmodel.ResourceLoadingViewModel
import com.mdtlabs.ncd.ui.screening.GeneralDetailsActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ResourceLoadingScreen : BaseActivity() {

    private lateinit var binding: ActivityResourceLoadingScreenBinding

    private val viewModel: ResourceLoadingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResourceLoadingScreenBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        viewModel.metaDataComplete.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    startAsNewActivity(
                        Intent(
                            this@ResourceLoadingScreen,
                            GeneralDetailsActivity::class.java
                        )
                    )
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
            }
        })

    }


}