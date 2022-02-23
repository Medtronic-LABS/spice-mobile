package com.mdtlabs.ncd.ui.enrollment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.ActivityEnrollmentAssesmentBinding
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.listener.FormEventListener
import com.mdtlabs.ncd.formgeneration.model.FormLayout
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.enrollment.viewmodel.EnrollAssessmentViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class EnrollAssessmentActivity : BaseActivity(), FormEventListener {

    lateinit var binding: ActivityEnrollmentAssesmentBinding

    private val viewModel: EnrollAssessmentViewModel by viewModels()

    private lateinit var formGenerator: FormGenerator

    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                data?.let { resultIntent ->
                    formGenerator.onSpinnerActivityResult(resultIntent)
                }
            }
        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEnrollmentAssesmentBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.enrollment))
        initializeFormGenerator()
    }

    private fun initializeFormGenerator() {
        formGenerator =
            FormGenerator(this, binding.llForm, resultLauncher, this, binding.scrollView)
        viewModel.fetchWorkFlow(DefinedParams.Assessment)
        attachObservers()
    }

    private fun attachObservers() {
        viewModel.formResponseLiveData.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    val formList = resourceState.data?.formLayout
                    formList?.let {
                        formGenerator.populateViews(it)
                    }
                }
            }
        })

    }

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout>?) {
        startActivity(Intent(this, EnrollmentSummaryActivity::class.java))
    }

    override fun fieldAction(id: String, value: Any) {

    }

    override fun onBPInstructionClicked(informationList: ArrayList<String>) {

    }

}