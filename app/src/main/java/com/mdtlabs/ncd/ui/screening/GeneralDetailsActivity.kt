package com.mdtlabs.ncd.ui.screening

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.RadioGroup
import androidx.activity.viewModels
import androidx.core.content.res.ResourcesCompat
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.common.CustomSpinnerAdapter
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityGeneralDetailsBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.screening.viewmodel.GeneralDetailsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GeneralDetailsActivity : BaseActivity(), View.OnClickListener,
    RadioGroup.OnCheckedChangeListener {

    private lateinit var binding: ActivityGeneralDetailsBinding
    private var adapter: CustomSpinnerAdapter? = null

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
        setListeners()
        attachObserver()
    }

    private fun setListeners() {

        binding.etSiteChange.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                adapterView: AdapterView<*>?,
                view: View?,
                pos: Int,
                itemId: Long
            ) {
                adapter?.getData(pos)?.let {
                    processSiteSelection(it)
                }
            }

            override fun onNothingSelected(p0: AdapterView<*>?) {

            }

        }
    }

    /**
     * Initialize Views, Listeners And Other Objects
     */
    private fun init() {
        binding.tvTitleCategory.markMandatory()
        binding.tvTitleType.markMandatory()
        binding.btnNext.setOnClickListener(this)
        binding.rgCategoryRow1.setOnCheckedChangeListener(this)
        binding.rgCategoryRow2.setOnCheckedChangeListener(this)
        binding.rgType.setOnCheckedChangeListener(this)
        binding.rbClinic.isChecked = true
        viewModel.fetchAccountSiteList()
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

        viewModel.accountSiteListLiveData.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    val list = ArrayList<Map<String, Any>>()
                    resourceState.data?.forEach { site ->
                        StringConverter.convertSiteModelToMap(site)?.let {
                            list.add(it)
                        }
                    }
                    adapter = CustomSpinnerAdapter(this)
                    adapter?.setData(list)
                    binding.etSiteChange.adapter = adapter

                    SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->

                        val index =
                            list.indexOfFirst { it.containsKey(DefinedParams.id) && it[DefinedParams.id] != null && it[DefinedParams.id] == siteEntity.id }
                        if (index >= 0) {
                            binding.etSiteChange.setSelection(index)
                        }
                    }
                }
                ResourceState.ERROR -> {
                    hideLoading()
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
                        binding.rbCamp.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
                        binding.rbDoorToDoor.typeface = ResourcesCompat.getFont(this, R.font.inter_regular)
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

    private fun processSiteSelection(map: Map<String, Any>) {

        map.let {
            viewModel.siteDetail.site_name =
                if (it.containsKey(DefinedParams.NAME)) it.get(DefinedParams.NAME) as String else ""
            viewModel.siteDetail.site_id =
                if (it.containsKey(DefinedParams.ID)) it.get(DefinedParams.ID) as String else ""
            viewModel.siteDetail.tenant_id =
                if (it.containsKey(DefinedParams.TenantId)) it.get(DefinedParams.TenantId) as String else ""
        }
    }

}
