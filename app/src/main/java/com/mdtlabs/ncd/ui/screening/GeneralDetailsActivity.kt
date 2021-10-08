package com.mdtlabs.ncd.ui.screening

import android.os.Bundle
import android.view.View
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.databinding.ActivityGeneralDetailsBinding
import com.mdtlabs.ncd.ui.BaseActivity

class GeneralDetailsActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding: ActivityGeneralDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGeneralDetailsBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.general_details), true) {
            handleHomeClick()
        }
        initializeGeneralDetailsView()
    }

    /**
     * method to initialize general views
     */
    private fun initializeGeneralDetailsView() {
        binding.tvTitleState.markMandatory()
        binding.tvTitleCountry.markMandatory()
        binding.tvTitleCategory.markMandatory()
        binding.tvTitleScreenType.markMandatory()
        binding.btnNext.setOnClickListener(this)
    }

    private fun handleHomeClick() {

    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnNext -> {
                validateInputsAndProceed()
            }
        }
    }

    private fun validateInputsAndProceed(): Boolean {
        var result = true
        val country = binding.etCountry.text
        val state = binding.etState.text
        val chosenCategory = binding.etCategory.text
        val screeningType = binding.etScreenType.text
        if (country.isNullOrEmpty()) {
            binding.tvErrorMessageCountry.visibility = View.VISIBLE
            binding.tvErrorMessageCountry.text = getString(R.string.default_user_input_error)
            result = false
        } else {
            binding.tvErrorMessageCountry.visibility = View.INVISIBLE
        }
        if (state.isNullOrEmpty()) {
            binding.tvErrorMessageState.visibility = View.VISIBLE
            binding.tvErrorMessageState.text = getString(R.string.default_user_input_error)
            result = false
        } else {
            binding.tvErrorMessageState.visibility = View.INVISIBLE
        }
        if (chosenCategory.isNullOrEmpty()) {
            binding.tvErrorMessageCategory.visibility = View.VISIBLE
            binding.tvErrorMessageCategory.text = getString(R.string.default_user_input_error)
            result = false
        } else {
            binding.tvErrorMessageCategory.visibility = View.INVISIBLE
        }
        if (screeningType.isNullOrEmpty()) {
            binding.tvErrorMessageScreeningType.visibility = View.VISIBLE
            binding.tvErrorMessageScreeningType.text = getString(R.string.default_user_input_error)
            result = false
        } else {
            binding.tvErrorMessageScreeningType.visibility = View.INVISIBLE
        }
        return result
    }
}