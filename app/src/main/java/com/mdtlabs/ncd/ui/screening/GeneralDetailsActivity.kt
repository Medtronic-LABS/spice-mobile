package com.mdtlabs.ncd.ui.screening

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RadioGroup
import com.google.gson.Gson
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityGeneralDetailsBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.screening.model.SiteDetails

class GeneralDetailsActivity : BaseActivity(), View.OnClickListener,
    RadioGroup.OnCheckedChangeListener {

    private lateinit var binding: ActivityGeneralDetailsBinding
    private val siteDetails = SiteDetails()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGeneralDetailsBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.general_details), false)
        init()
    }

    /**
     * Initialize Views, Listeners And Other Objects
     */
    private fun init() {
        binding.tvTitleCategory.markMandatory()
        binding.tvTitleType.markMandatory()
        binding.btnNext.setOnClickListener(this)
        binding.rgCategory.setOnCheckedChangeListener(this)
        binding.rgType.setOnCheckedChangeListener(this)
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnNext -> {
                siteDetails.siteName = binding.tvSiteName.text.toString()
                val siteDetailsString = Gson().toJson(siteDetails)
                SecuredPreference.putString(
                    SecuredPreference.EnvironmentKey.SITE_DETAIL.name,
                    siteDetailsString
                )
                val intent = Intent(this, StatsActivity::class.java)
                startActivity(intent)
            }
        }
    }

    /**
     * Validate All The Required Fields Are Selected
     * */
    private fun validateToEnableNext(): Boolean {
        val categorySelected = binding.rgCategory.checkedRadioButtonId != -1

        val categoryId = binding.rgCategory.checkedRadioButtonId
        val typeSelected = if (categoryId == R.id.rbCommunity) {
            binding.rgType.checkedRadioButtonId != -1
        } else {
            true
        }

        return categorySelected && typeSelected
    }

    override fun onCheckedChanged(radioGroup: RadioGroup, radioButton: Int) {
        when (radioGroup.id) {
            R.id.rgCategory -> {
                when (radioButton) {
                    R.id.rbCommunity -> {
                        siteDetails.category = getString(R.string.community)
                        showType(true)
                    }
                    R.id.rbClinic -> {
                        siteDetails.category = getString(R.string.clinic)
                        showType(false)
                    }
                    R.id.rbPharmacy -> {
                        siteDetails.category = getString(R.string.pharmacy)
                        showType(false)
                    }
                }
            }
            R.id.rgType -> {
                when (radioButton) {
                    R.id.rbCamp -> {
                        siteDetails.categoryType = getString(R.string.camp)
                    }
                    R.id.rbDoorToDoor -> {
                        siteDetails.categoryType = getString(R.string.door_to_door)
                    }
                }
            }
        }
        val fieldsAreValidated = validateToEnableNext()
        binding.btnNext.isEnabled = fieldsAreValidated

    }


    /**
     *   To show category type.
     *   The category type should be shown only on the selected 'Category' is 'Community'.
     * */
    private fun showType(hasToBeShown: Boolean) {
        if (hasToBeShown) {
            binding.rgType.visibility = View.VISIBLE
            binding.tvTitleType.visibility = View.VISIBLE
        } else {
            binding.rgType.visibility = View.GONE
            binding.tvTitleType.visibility = View.GONE

            binding.rgType.clearCheck()
        }
    }
}
