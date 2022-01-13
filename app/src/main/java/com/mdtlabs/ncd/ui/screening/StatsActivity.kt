package com.mdtlabs.ncd.ui.screening

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityScreeningStatsBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.home.HomeScreenActivity
import com.mdtlabs.ncd.ui.screening.viewmodel.StatsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class StatsActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityScreeningStatsBinding

    private val viewModel: StatsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScreeningStatsBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            isToolbarVisible = true,
            getString(R.string.screening),
            isHomeVisible = true,
            callback = { onBackClicked() },
            callbackHome = { onHomeClicked() }
        )
        initializeGeneralDetailsView()
    }

    override fun onClick(button: View) {
        when (button.id) {
            R.id.btnScreenNextPatient -> {
                binding.btnScreenNextPatient.isEnabled = false
                startActivity(Intent(this@StatsActivity, TermsAndConditionActivity::class.java))
                binding.btnScreenNextPatient.isEnabled = true
            }
        }
    }

    /**
     * Method To Initialize Views, Listeners And Other Objects
     */
    private fun initializeGeneralDetailsView() {
        viewModel.isStatsFromSummary =
            intent.getBooleanExtra(IntentConstants.IntentStatsFromSummary, false)
        SecuredPreference.getChosenSiteEntity()?.let { siteDetails ->
            binding.tvSiteName.text = siteDetails.site_name
            binding.tvScreeningCategory.text = siteDetails.category
            if (!siteDetails.category_display_type.isNullOrEmpty()) {
                binding.tvScreeningType.text = siteDetails.category_display_type
                binding.clScreeningTypeHolder.visibility = View.VISIBLE
            } else {
                binding.clScreeningTypeHolder.visibility = View.INVISIBLE
            }
        }
        viewModel.screenedPatientCount.observe(this, { count ->
            binding.tvPeopleScreened.text = count.toString()
        })
        viewModel.referredPatientCount.observe(this, { count ->
            binding.tvPeopleReferred.text = count.toString()
        })
        if (viewModel.isStatsFromSummary) {
            hideBackButton()
        } else {
            showBackButton()
        }
        binding.btnScreenNextPatient.setOnClickListener(this)
    }

    private fun onHomeClicked() {
        startAsNewActivity(Intent(this, HomeScreenActivity::class.java))
    }

    private fun onBackClicked() {
        if (viewModel.isStatsFromSummary) {
            onHomeClicked()
        } else {
            super.onBackPressed()
        }
    }

    override fun onBackPressed() {
        onBackClicked()
    }


}