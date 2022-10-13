package com.medtroniclabs.spice.ui.medicalreview.nutritionist

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.LifeStyleManagement
import com.medtroniclabs.spice.data.model.Lifestyle
import com.medtroniclabs.spice.data.model.PatientDetailsModel
import com.medtroniclabs.spice.data.model.PatientLifestyleModel
import com.medtroniclabs.spice.databinding.ActivityNutritionistBinding
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.medicalreview.dialog.GeneralSuccessDialog
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import java.util.*

class NutritionistActivity : BaseActivity(), ValidationListener, View.OnClickListener {

    private lateinit var binding: ActivityNutritionistBinding
    private val viewModel: NutritionistViewModel by viewModels()
    private val patientViewModel: PatientDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNutritionistBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            isToolbarVisible = true,
            isBackVisible = true,
            isHomeVisible = true
        )
        initView()
        attachObserver()
    }

    private fun attachObserver() {
        patientViewModel.patientDetailsResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> loadPatientInfo(resourceState.data)
            }
        }
        viewModel.patientLifestyleList.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    hideLoading()
                    loadPatientLifestyleList(resourceState.data)
                }
            }
        }
        viewModel.updatePatientLifestyle.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    hideLoading()

                    val message = resourceState.data?.message
                        ?: getString(R.string.life_style_saved_successfully)

                    GeneralSuccessDialog.newInstance(
                        this,
                        getString(R.string.life_style), message,
                        needHomeNav = false, callback = {
                            if (it)
                                getLifestyleList()
                        }
                    ).show(supportFragmentManager, GeneralSuccessDialog.TAG)
                }
            }
        }
        viewModel.historyLifestyleList.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    hideLoading()
                    binding.clLifeStyleHistory.visibility = View.VISIBLE
                    loadHistoryLifestyleList(resourceState.data)
                }
            }
        }
    }

    private fun loadPatientLifestyleList(data: ArrayList<LifeStyleManagement>?) {
        binding.tvNoRecord.visibility = View.GONE
        data?.let { list ->
            if (list.isEmpty()) {
                binding.rvPatientLifestyleList.visibility = View.GONE
                binding.tvNoRecord.visibility = View.VISIBLE
            } else {
                binding.rvPatientLifestyleList.visibility = View.VISIBLE
                val nutritionistAdapter = NutritionistAdapter(list, this)
                binding.rvPatientLifestyleList.layoutManager = LinearLayoutManager(this)
                binding.rvPatientLifestyleList.adapter = nutritionistAdapter
            }
        }
        resetDefaults()
    }

    private fun resetDefaults() {
        binding.apply {
            btnDone.isEnabled = false
            clLifeStyleHistory.visibility = View.GONE
            tvViewHistory.text = getString(R.string.view_history)
        }
    }

    private fun loadPatientInfo(data: PatientDetailsModel?) {
        data?.let { it ->
            binding.tvProgramId.text = it.program_id ?: "-"
            binding.tvNationalId.text = it.national_id ?: "-"
            binding.tvPatientRisk.text = it.cvd_risk_level ?: "-"
            it.bmi?.let { bmi ->
                binding.tvBMI.text = String.format(Locale.US, "%.2f", bmi)
            }
            it.lifestyle?.let {
                binding.tvSmokingStatus.text = it.smoking_status ?: "-"
                binding.tvAlcoholStatus.text = it.alcohol_status ?: "-"
                binding.tvDietNutrition.text = it.nutrition ?: "-"
                binding.tvPhysicalActivity.text = it.physical_activity ?: "-"
            }

            it.first_name?.let { firstName ->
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

    private fun initView() {
        viewModel.patient_track_id = intent.getStringExtra(IntentConstants.IntentPatientID)
        viewModel.patient_visit_id = intent.getStringExtra(IntentConstants.IntentVisitId)
        viewModel.tenant_id = SecuredPreference.getSelectedSiteEntity()?.tenantId
        patientViewModel.patientId = viewModel.patient_track_id

        binding.btnDone.safeClickListener(this)
        binding.tvViewHistory.safeClickListener(this)
        binding.btnAddLifestyle.safeClickListener(this)

        getPatientDetails()

        getLifestyleList()
    }

    private fun getPatientDetails() {
        patientViewModel.getPatientDetails(
            is_assessment_data_required = false,
            is_prescriber_required = false,
            is_lifestyle_required = true
        )
    }

    private fun getLifestyleList() {
        val request = PatientLifestyleModel(
            patient_track_id = viewModel.patient_track_id,
            tenant_id = viewModel.tenant_id,
            is_nutritionist = true,
            is_nutrition_history_required = false
        )
        viewModel.getPatientLifestyleList(request)
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnDone -> updateLifestyles()
            R.id.tvViewHistory -> showLifeStyleHistory()
            R.id.btnAddLifestyle -> createNewLifestyle()
        }
    }

    private fun showLifeStyleHistory() {
        if (binding.clLifeStyleHistory.visibility == View.GONE) {
            binding.tvViewHistory.text = getString(R.string.hide_history)
            getHistoryLifestyleList()
        } else {
            binding.tvViewHistory.text = getString(R.string.view_history)
            binding.clLifeStyleHistory.visibility = View.GONE
        }
    }

    private fun updateLifestyles() {
        val lifeStyleList = ArrayList<Lifestyle>()
        viewModel.patientLifestyleList.value?.data?.forEach {
            if (!it.lifestyle_assessment.isNullOrBlank()) {
                lifeStyleList.add(
                    Lifestyle(
                        _id = it._id,
                        lifestyle_assessment = it.lifestyle_assessment,
                        other_note = it.other_note
                    )
                )
            }
        }

        if (lifeStyleList.isNotEmpty()) {
            val request = PatientLifestyleModel(
                patient_track_id = viewModel.patient_track_id,
                patient_visit_id = viewModel.patient_visit_id,
                lifestyle = lifeStyleList
            )
            viewModel.updatePatientLifestyle(request)
        } else {
            showErrorDialogue(getString(R.string.error),getString(R.string.default_user_input_error), false) {}
        }
    }

    private fun getHistoryLifestyleList() {
        val request = PatientLifestyleModel(
            patient_track_id = viewModel.patient_track_id,
            tenant_id = viewModel.tenant_id,
            is_nutritionist = true,
            is_nutrition_history_required = true
        )
        viewModel.getHistoryLifestyleList(request)
    }

    private fun loadHistoryLifestyleList(data: ArrayList<LifeStyleManagement>?) {
        binding.tvNoHistoryRecord.visibility = View.GONE
        data?.let { list ->
            if (list.isEmpty()) {
                binding.rvHistoryLifestyleList.visibility = View.GONE
                binding.tvNoHistoryRecord.visibility = View.VISIBLE
            } else {
                binding.rvHistoryLifestyleList.visibility = View.VISIBLE
                val nutritionistHistoryAdapter = NutritionistHistoryAdapter(list)
                binding.rvHistoryLifestyleList.layoutManager = LinearLayoutManager(this)
                binding.rvHistoryLifestyleList.adapter = nutritionistHistoryAdapter
            }
        }
    }

    override fun checkValidation() {
        var isValid = false
        viewModel.patientLifestyleList.value?.data?.forEach {
            if (!it.lifestyle_assessment.isNullOrBlank()) {
                isValid = true
                return@forEach
            }
        }
        binding.btnDone.isEnabled = isValid
    }

    private fun createNewLifestyle() {
        CreateLifestyleDialogFragment.newInstance { isPositiveResult ->
            if (isPositiveResult) {
                resetDefaults()
                GeneralSuccessDialog.newInstance(
                    this,
                    getString(R.string.life_style),
                    getString(R.string.life_style_created_successfully),
                    needHomeNav = viewModel.patientLifestyleList.value?.data?.isEmpty() == true
                ).show(supportFragmentManager, GeneralSuccessDialog.TAG)
            }
        }.show(supportFragmentManager, CreateLifestyleDialogFragment.TAG)
    }
}