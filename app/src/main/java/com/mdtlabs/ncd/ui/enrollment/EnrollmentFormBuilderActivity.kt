package com.mdtlabs.ncd.ui.enrollment

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.data.model.ScreeningRequestModel
import com.mdtlabs.ncd.databinding.ActivityEnrollmentFormBuilderBinding
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.listener.FormEventListener
import com.mdtlabs.ncd.formgeneration.model.FormLayout
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.FormResultGenerator
import com.mdtlabs.ncd.ui.enrollment.viewmodel.EnrollmentFormBuilderViewModel
import com.mdtlabs.ncd.ui.landing.LandingActivity
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

@AndroidEntryPoint
class EnrollmentFormBuilderActivity : BaseActivity(), FormEventListener {

    lateinit var binding: ActivityEnrollmentFormBuilderBinding

    private val viewModel: EnrollmentFormBuilderViewModel by viewModels()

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
        binding = ActivityEnrollmentFormBuilderBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            getString(R.string.enrollment),
            true,
            callbackHome = {
                startAsNewActivity(Intent(this, LandingActivity::class.java))
            })
        initializeFormGenerator()
    }

    private fun initializeFormGenerator() {
        formGenerator =
            FormGenerator(this, binding.llForm, resultLauncher, this, binding.scrollView)
        viewModel.fetchWorkFlow(DefinedParams.Enrolment)
        attachObservers()
    }

    private fun attachObservers() {
        viewModel.formResponseLiveData.observe(this) { resourceState ->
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
        }

        viewModel.screeningDetailsLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    formGenerator.onValidationCompleted(
                        isSuccess = false,
                        errorText = resourceState.message
                    )
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    formGenerator.onValidationCompleted(screeningDetails = resourceState.data)
                }
            }
        }
    }

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout>?) {
        val result = serverData?.let {
            FormResultGenerator().groupValuesAsMap(
                context = this,
                serverData = it,
                resultHashMap
            )
        }
        Timber.d(StringConverter.convertGivenMapToString(result))
        startActivity(
            Intent(
                this@EnrollmentFormBuilderActivity,
                EnrollAssessmentActivity::class.java
            )
        )
    }

    override fun fieldAction(id: String, value: Any) {
        if (id.equals(DefinedParams.National_Id, ignoreCase = true)) {
            val model = ScreeningRequestModel(national_id = (value as String))
            viewModel.getScreeningDetails(model)
        }
    }

    override fun onBPInstructionClicked(informationList: ArrayList<String>) {

    }
}