package com.mdtlabs.ncd.ui.screening

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.TranslateLanguage
import com.mdtlabs.ncd.custom.GeneralInfoDialog
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityScreeningFormBuilderBinding
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.listener.FormEventListener
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.screening.viewmodel.ScreeningFormBuilderViewModel
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class ScreeningFormBuilderActivity : BaseActivity(), FormEventListener {

    @Inject
    lateinit var translateLanguage: TranslateLanguage

    private lateinit var binding: ActivityScreeningFormBuilderBinding


    private val viewModel: ScreeningFormBuilderViewModel by viewModels()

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
        binding = ActivityScreeningFormBuilderBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            getString(R.string.screening),)
        Timber.d(translateLanguage.translate("First Name"))
        formGenerator = FormGenerator(this, binding.llForm, resultLauncher, this)
        viewModel.fetchWorkFlow(DefinedParams.Screening)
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

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>) {
        showLoading()
        SecuredPreference.putScreeningEntry(resultHashMap)
        startActivity(Intent(this, ScreeningSummaryActivity::class.java))
        hideLoading()
    }

    override fun fieldAction(id: String) {
        if (id == DefinedParams.nationalId) {
            Timber.log(1, "National id touched")
        }
    }

    override fun onBpInstructionClicked(informationList: ArrayList<String>) {
        GeneralInfoDialog.
        newInstance(
            getString(R.string.bp_check_instructions),
            getString(R.string.bp_measure),
            informationList
        ).show(supportFragmentManager, GeneralInfoDialog.TAG)
    }

}