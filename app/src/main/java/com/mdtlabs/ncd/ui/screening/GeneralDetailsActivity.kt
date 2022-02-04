package com.mdtlabs.ncd.ui.screening

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RadioGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.res.ResourcesCompat
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.common.AppConstants
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityGeneralDetailsBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.screening.viewmodel.GeneralDetailsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GeneralDetailsActivity : BaseActivity(), View.OnClickListener,
    RadioGroup.OnCheckedChangeListener {

    private lateinit var binding: ActivityGeneralDetailsBinding

    private val viewModel: GeneralDetailsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGeneralDetailsBinding.inflate(layoutInflater)
        setMainContentView(binding.root,
            true, getString(R.string.screening),
            isBackVisible = false,
            isHomeVisible = true,
            callbackHome = { handleHomeClick() })
        init()
    }

    /**
     * Initialize Views, Listeners And Other Objects
     */
    private fun init() {
        binding.tvTitleCategory.markMandatory()
        binding.tvTitleType.markMandatory()
        binding.etSiteChange.setOnClickListener(this)
        binding.btnNext.setOnClickListener(this)
        binding.rgCategoryRow1.setOnCheckedChangeListener(this)
        binding.rgCategoryRow2.setOnCheckedChangeListener(this)
        binding.rgType.setOnCheckedChangeListener(this)
        binding.rbClinic.isChecked = true
        SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
            binding.etSiteChange.text = siteEntity.name
            viewModel.siteDetail.site_id = siteEntity.id
            viewModel.siteDetail.site_name = siteEntity.name
            viewModel.siteDetail.tenant_id = siteEntity.tenantId
        }
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.siteDetailSaved.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                    binding.btnNext.isEnabled = true
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    if (resourceState.data != null && resourceState.data) {
                        val intent = Intent(this, StatsActivity::class.java)
                        startActivity(intent)
                    }
                    binding.btnNext.isEnabled = true
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    binding.btnNext.isEnabled = true
                }
            }
        })
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnNext -> {
                binding.btnNext.isEnabled = false
                viewModel.saveChosenSiteDetails()
            }
            R.id.etSiteChange -> {
                val intent = Intent(this, ScreeningAccountSiteChangeActivity::class.java)
                intent.putExtra(IntentConstants.IntentSelectedSite, viewModel.siteDetail.site_id)
                resultLauncher.launch(intent)
            }
        }
    }

    /**
     * Validate All The Required Fields Are Selected
     * */
    private fun validateToEnableNext(): Boolean {
        val categorySelected = binding.rgCategoryRow1.checkedRadioButtonId != -1 || binding.rgCategoryRow2.checkedRadioButtonId != -1

        val categoryId = binding.rgCategoryRow2.checkedRadioButtonId
        val typeSelected = if (categoryId == R.id.rbCommunity) {
            binding.rgType.checkedRadioButtonId != -1
        } else {
            true
        }
        return categorySelected && typeSelected
    }

    private var isChecking = true
    override fun onCheckedChanged(radioGroup: RadioGroup, radioButton: Int) {
        if (radioButton != -1 && isChecking) {
            isChecking = false
            if (radioButton == R.id.rbClinic || radioButton == R.id.rbPharmacy) {
                binding.rgCategoryRow2.clearCheck()
            } else if (radioButton == R.id.rbCommunity) {
                binding.rgCategoryRow1.clearCheck()
            }
        }
        isChecking = true
        when (radioGroup.id) {
            R.id.rgCategoryRow1 -> {
                when (radioButton) {
                    R.id.rbPharmacy -> {
                        changeRadioGroupTypeFace(R.id.rbPharmacy)
                        viewModel.siteDetail.category = getString(R.string.pharmacy)
                        showType(false)
                    }
                    R.id.rbClinic -> {
                        changeRadioGroupTypeFace(R.id.rbClinic)
                        viewModel.siteDetail.category = getString(R.string.clinic)
                        showType(false)
                    }
                }
            }
            R.id.rgCategoryRow2 -> {
                when (radioButton) {
                    R.id.rbCommunity -> {
                        changeRadioGroupTypeFace(R.id.rbCommunity)
                        viewModel.siteDetail.category = getString(R.string.community)
                        showType(true)
                    }
                }
            }
            R.id.rgType -> {
                when (radioButton) {
                    R.id.rbCamp -> {
                        changeTypeRadioGroup(R.id.rbCamp)
                        viewModel.siteDetail.category_display_type = getString(R.string.camp)
                        viewModel.siteDetail.category_type = DefinedParams.Camp
                    }
                    R.id.rbDoorToDoor -> {
                        changeTypeRadioGroup(R.id.rbDoorToDoor)
                        viewModel.siteDetail.category_display_type = getString(R.string.door_to_door)
                        viewModel.siteDetail.category_type = DefinedParams.DoorToDoor
                    }
                    else -> {
                        binding.rbCamp.typeface = ResourcesCompat.getFont(this,R.font.inter_regular)
                        binding.rbDoorToDoor.typeface = ResourcesCompat.getFont(this,R.font.inter_regular)
                        viewModel.siteDetail.category_display_type = null
                        viewModel.siteDetail.category_type = null
                    }
                }
            }
        }

        val fieldsAreValidated = validateToEnableNext()
        binding.btnNext.isEnabled = fieldsAreValidated

    }

    private fun changeTypeRadioGroup(typeRadioButtonId: Int) {
        when (typeRadioButtonId) {
            R.id.rbCamp -> {
                binding.rbCamp.typeface = ResourcesCompat.getFont(this, R.font.inter_bold)
                binding.rbDoorToDoor.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
            }
            R.id.rbDoorToDoor -> {
                binding.rbCamp.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
                binding.rbDoorToDoor.typeface = ResourcesCompat.getFont(this, R.font.inter_bold)
            }
        }
    }

    private fun changeRadioGroupTypeFace(radioButtonId: Int) {
        when (radioButtonId) {
            R.id.rbCommunity -> {
                binding.rbPharmacy.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
                binding.rbClinic.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
                binding.rbCommunity.typeface = ResourcesCompat.getFont(this, R.font.inter_bold)
            }
            R.id.rbClinic -> {
                binding.rbCommunity.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
                binding.rbPharmacy.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
                binding.rbClinic.typeface = ResourcesCompat.getFont(this, R.font.inter_bold)
            }
            R.id.rbPharmacy -> {
                binding.rbCommunity.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
                binding.rbClinic.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
                binding.rbPharmacy.typeface = ResourcesCompat.getFont(this, R.font.inter_bold)
            }
        }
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
            binding.rgType.clearCheck()
            binding.rgType.visibility = View.GONE
            binding.tvTitleType.visibility = View.GONE
        }
    }

    private fun handleHomeClick() {
        super.onBackPressed()
    }

    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                data?.let { resultIntent ->
                    processSiteSelection(resultIntent)
                }
            }
        }

    private fun processSiteSelection(resultIntent: Intent) {
        val siteModel: SiteEntity? =
            resultIntent.getSerializableExtra(AppConstants.INTENT_SPINNER_SELECTED_ITEM) as SiteEntity?
        siteModel ?: return
        siteModel.apply {
            binding.etSiteChange.text = name
            viewModel.siteDetail.site_name = name
            viewModel.siteDetail.site_id = id
            viewModel.siteDetail.tenant_id = tenantId
        }
    }

}
