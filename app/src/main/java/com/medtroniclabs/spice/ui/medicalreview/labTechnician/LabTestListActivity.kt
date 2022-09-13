package com.medtroniclabs.spice.ui.medicalreview.labTechnician

import android.os.Bundle
import androidx.activity.viewModels
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.data.model.PatientDetailsModel
import com.medtroniclabs.spice.databinding.ActivityLabtestListBinding
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.LabTestViewModel
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LabTestListActivity: BaseActivity() {

    private lateinit var binding: ActivityLabtestListBinding

    private val viewModel: LabTestViewModel by viewModels()

    private val patientViewModel: PatientDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLabtestListBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, isHomeVisible = true, isBackVisible = true)
        initView()
        attachObserver()
    }

    private fun initView() {
        viewModel.patientTrackId = intent.getStringExtra(IntentConstants.IntentPatientID) ?: ""
        viewModel.patientVisitId = intent.getStringExtra(IntentConstants.IntentVisitId) ?: ""
        patientViewModel.patientId = viewModel.patientTrackId
        replaceFragmentInId<LabTestResultsFragment>(binding.labTestListFragment.id)
        patientViewModel.getPatientDetails(false)
        viewModel.getLabTestList(true)
    }

    private fun attachObserver() {

        patientViewModel.patientDetailsResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    hideLoading()
                    loadPatientInfo(resourceState.data)
                }
            }
        }
    }

    private fun loadPatientInfo(data: PatientDetailsModel?) {
        data?.let {
            binding.tvProgramId.text = it.program_id ?: "-"
            binding.tvNationalId.text = it.national_id ?: "-"

            binding.tvDiagnoses.text = getString(R.string.separator_hyphen)
            val diagnosisList =
                if (it.is_confirm_diagnosis) it.confirm_diagnosis else it.provisional_diagnosis
            diagnosisList?.let { list ->
                if (list.size > 0) {
                    var diagnosisText = list.joinToString(separator = ", ")
                    if (!it.is_confirm_diagnosis)
                        diagnosisText =
                            "$diagnosisText ${getString(R.string.provisional_text)}"
                    binding.tvDiagnoses.text = diagnosisText
                }
            }
            it.cvd_risk_score?.let { score ->
                binding.tvCVD.text = StringConverter.appendTexts(
                    "${score}%",
                    it.cvd_risk_level, separator = "-"
                )
                val textColor = CommonUtils.cvdRiskColorCode(score.toDouble(), this)
                binding.tvCVD.setTextColor(textColor)
            }
            data.first_name?.let { firstName ->
                val text = StringConverter.appendTexts(firstText = firstName, data.last_name)
                setTitle(
                    StringConverter.appendTexts(
                        firstText = text,
                        data.age?.toInt().toString(),
                        data.gender,
                        separator = "-"
                    )
                )
            }
        }
    }

    private inline fun <reified fragment : Fragment> replaceFragmentInId(
        id: Int? = null,
        bundle: Bundle? = null,
        tag: String? = null
    ) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(id ?: binding.labTestListFragment.id, args = bundle, tag = tag)
        }
    }
}