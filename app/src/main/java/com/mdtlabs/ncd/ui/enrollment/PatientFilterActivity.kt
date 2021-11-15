package com.mdtlabs.ncd.ui.enrollment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.AppConstants
import com.mdtlabs.ncd.databinding.ActivityPatientFilterBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.Diagnosis
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.Ward
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.enrollment.viewmodel.PatientFilterViewModel
import com.mdtlabs.ncd.ui.formsupport.SpinnerSelectionActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PatientFilterActivity : BaseActivity(), View.OnClickListener {
    lateinit var binding: ActivityPatientFilterBinding
    private val viewModel: PatientFilterViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPatientFilterBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.filter_patient))

        init()
    }

    private fun init() {
        viewModel.getWardList()
        viewModel.getDiagnosisList()
        attachObservers()
    }

    private fun attachObservers() {
        binding.spWard.setOnClickListener(this)
        binding.spDiagnosis.setOnClickListener(this)
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.spWard -> {
                viewModel.wardList.value?.data?.let {
                    if (it.isNotEmpty()) {
                        val intent = Intent(this, SpinnerSelectionActivity::class.java)
                        intent.putExtra(AppConstants.INTENT_SPINNER_ITEMS, it)
                        intent.putExtra(AppConstants.INTENT_ID, Ward)
                        resultLauncher.launch(intent)
                    }
                }

            }
            R.id.spDiagnosis -> {
                viewModel.diagnosisList.value?.data?.let {
                    if (it.isNotEmpty()) {
                        val intent = Intent(this, SpinnerSelectionActivity::class.java)
                        intent.putExtra(AppConstants.INTENT_SPINNER_ITEMS, it)
                        intent.putExtra(AppConstants.INTENT_ID, Diagnosis)
                        resultLauncher.launch(intent)
                    }
                }

            }
        }
    }

    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                data?.let { resultIntent ->
                    if (resultIntent.hasExtra(AppConstants.INTENT_SPINNER_SELECTED_ITEM)
                        && resultIntent.hasExtra(AppConstants.INTENT_ID)
                    ) {
                        when (resultIntent.getStringExtra(AppConstants.INTENT_ID)) {
                            Ward -> {
                                val selectedItem =
                                    resultIntent.getSerializableExtra(AppConstants.INTENT_SPINNER_SELECTED_ITEM) as ArrayList<Map<String, Any>>
                                if (selectedItem.isNotEmpty()) {
                                    binding.spWard.text =
                                        selectedItem[0][DefinedParams.NAME] as String? ?: ""
                                }
                            }
                            Diagnosis -> {
                                val selectedItem =
                                    resultIntent.getSerializableExtra(AppConstants.INTENT_SPINNER_SELECTED_ITEM) as ArrayList<Map<String, Any>>
                                if (selectedItem.isNotEmpty()) {
                                    binding.spDiagnosis.text =
                                        selectedItem[0][DefinedParams.NAME] as String? ?: ""
                                }
                            }
                        }
                    }
                }
            }
        }
}