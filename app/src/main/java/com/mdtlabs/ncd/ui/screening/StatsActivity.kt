package com.mdtlabs.ncd.ui.screening

import android.content.Intent
import android.os.Bundle
import android.view.View
import com.google.gson.Gson
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityStatsBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.screening.model.SiteDetails

class StatsActivity : BaseActivity(), View.OnClickListener {
    lateinit var binding: ActivityStatsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            isToolbarVisible = true,
            getString(R.string.screening),
            isHomeVisible = true,
            null,
            { onHomeClicked() }
        )
        initializeGeneralDetailsView()
    }

    override fun onClick(button: View) {
        when (button.id) {
            R.id.btnNext -> {
                startActivity(Intent(this@StatsActivity,TermsAndConditionActivity::class.java))
            }
        }
    }

    /**
     * Method To Initialize Views, Listeners And Other Objects
     */
    private fun initializeGeneralDetailsView() {
        val siteDetailsString = SecuredPreference.getString(SecuredPreference.EnvironmentKey.SITE_DETAIL.name, "")
        val siteDetails: SiteDetails = Gson().fromJson(siteDetailsString, SiteDetails::class.java)
        binding.tvSiteName.text = siteDetails.siteName
        binding.tvCategory.text = siteDetails.category
        if (siteDetails.categoryType != null) {
            binding.tvType.text = siteDetails.categoryType
        } else {
            binding.tvTitleType.visibility = View.GONE
            binding.tvType.visibility = View.GONE
        }
        binding.btnNext.setOnClickListener(this)
    }

    private fun onHomeClicked() {
        //  Todo
    }
}