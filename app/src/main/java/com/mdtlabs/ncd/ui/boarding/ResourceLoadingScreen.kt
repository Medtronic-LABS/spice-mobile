package com.mdtlabs.ncd.ui.boarding

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import com.mdtlabs.ncd.databinding.ActivityResourceLoadingScreenBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.DashboardActivity
import com.mdtlabs.ncd.ui.boarding.viewmodel.ResourceLoadingViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ResourceLoadingScreen : BaseActivity() {

    private lateinit var binding: ActivityResourceLoadingScreenBinding

    private val viewModel: ResourceLoadingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResourceLoadingScreenBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        viewModel.fetchLanguageInformation("ta")
        viewModel.translationComplete.observe(this, {
            if (it) {
                startAsNewActivity(
                    Intent(
                        this@ResourceLoadingScreen,
                        DashboardActivity::class.java
                    )
                )
            }
        })

    }


}