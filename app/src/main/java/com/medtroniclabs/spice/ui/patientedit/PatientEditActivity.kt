package com.medtroniclabs.spice.ui.patientedit

import android.app.Activity
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Observer
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.custom.GeneralInfoDialog
import com.medtroniclabs.spice.databinding.ActivityPatientEditBinding
import com.medtroniclabs.spice.databinding.ActivityScreeningFormBuilderBinding
import com.medtroniclabs.spice.formgeneration.FormGenerator
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.definedproperties.ViewType
import com.medtroniclabs.spice.formgeneration.listener.FormEventListener
import com.medtroniclabs.spice.formgeneration.model.FormLayout
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.patientedit.viewmodel.PatientEditViewModel
import com.medtroniclabs.spice.ui.screening.viewmodel.ScreeningFormBuilderViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PatientEditActivity : BaseActivity(), FormEventListener {

    private lateinit var binding: ActivityPatientEditBinding

    private lateinit var formGenerator: FormGenerator

    private val viewModel: PatientEditViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPatientEditBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            getString(R.string.patient_edit),
            isHomeVisible = true,
            callbackHome = {
                onHomeIconClicked()
            }
        )
        initializeFormBuilder()
        attachObserver()
    }

    private fun initializeFormBuilder() {
        formGenerator = FormGenerator(this, binding.llForm, resultLauncher, this, binding.scrollView)
        viewModel.fetchWorkFlow(DefinedParams.Enrolment)
    }

    private fun attachObserver() {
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
                        formGenerator.populateEditableViews(it)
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
                    formGenerator.onSpinnerActivityResult(resultIntent)
                }
            }
        }

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout?>?) {

    }

    override fun fieldAction(id: String, value: Any) {

    }

    override fun onBPInstructionClicked(
        title: String,
        informationList: ArrayList<String>,
        description: String?
    ) {
        GeneralInfoDialog.newInstance(
            title,
            description,
            informationList
        ).show(supportFragmentManager, GeneralInfoDialog.TAG)
    }

    override fun onRenderingComplete() {

    }

    override fun loadLocalCache(id: String, localDataCache: Any, selectedParent: String?) {

    }

    override fun onFormError() {

    }

    override fun onJsonMismatchError() {

    }
}