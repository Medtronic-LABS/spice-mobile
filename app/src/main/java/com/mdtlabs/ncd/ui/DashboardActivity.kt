package com.mdtlabs.ncd.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.TranslateLanguage
import com.mdtlabs.ncd.databinding.ActivityDashboardBinding
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class DashboardActivity : BaseActivity() {

    @Inject
    lateinit var translateLanguage: TranslateLanguage

    private lateinit var binding: ActivityDashboardBinding


    private val viewModel: DashboardViewModel by viewModels()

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

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true,getString(R.string.screening))
        Timber.d(translateLanguage.translate("First Name"))
        formGenerator = FormGenerator(this, binding.llForm, resultLauncher)
        viewModel.fetchWorkFlow(DefinedParams.Screening)
        viewModel.formResponseLiveData.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {

                }
                ResourceState.ERROR -> {

                }
                ResourceState.SUCCESS -> {
                    val formList = resourceState.data?.formLayout
                    formList?.let {
                        formGenerator.populateViews(it)
                    }
                }
            }

        })
    }
}