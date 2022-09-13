package com.medtroniclabs.spice.ui.medicalreview

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.hideKeyboard
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.MedicalReviewBaseRequest
import com.medtroniclabs.spice.data.model.PatientDetails
import com.medtroniclabs.spice.data.model.PatientDetailsModel
import com.medtroniclabs.spice.data.model.SearchResponse
import com.medtroniclabs.spice.databinding.ActivitySearchPatientBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.assessment.AssessmentViewModel
import com.medtroniclabs.spice.ui.enrollment.viewmodel.PatientListViewModel
import com.medtroniclabs.spice.ui.medicalreview.adapter.PatientsListAdapter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

open class SearchPatientActivity : BaseActivity(), View.OnClickListener, PatientSelectionListener {

    private val spContext: Context = this

    lateinit var binding: ActivitySearchPatientBinding

    open val patientListViewModel: PatientListViewModel by viewModels()
    open val assessmentViewModel: AssessmentViewModel by viewModels()

    private lateinit var patientsListAdapter: PatientsListAdapter

    private var totalPatientsFound = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchPatientBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.search_patient))
        initViews()
        setListener()
        setPatientListAdapter()
        if (assessmentViewModel.isMyPatientMedicalReview) {
            fetchPatientsList()
        }
        setObserver()
    }

    override fun onResume() {
        super.onResume()

        if (!binding.etPatientSearch.text.isNullOrBlank())
            assessmentViewModel.searchPatient(binding.etPatientSearch.text.toString(), true)
    }

    open fun initViews() {

        assessmentViewModel.isMyPatientMedicalReview =
            intent.getBooleanExtra(DefinedParams.IS_MY_PATIENT, false)

        val tabletSize = resources.getBoolean(R.bool.isLargeTablet)
        if (tabletSize) {
            patientListViewModel.spanCount = DefinedParams.span_count_3
        } else {
            patientListViewModel.spanCount = DefinedParams.span_count_1
        }
    }

    private fun setListener() {
        binding.btnSearch.safeClickListener(this)
    }

    //Patient list adapter
    private fun setPatientListAdapter() {
        patientsListAdapter = PatientsListAdapter(this)
        binding.rvPatientsList.apply {
            layoutManager =
                GridLayoutManager(this@SearchPatientActivity, patientListViewModel.spanCount)
            adapter = patientsListAdapter
        }
    }

    private fun fetchPatientsList() {
        lifecycleScope.launch {
            patientListViewModel.patients.collectLatest { pagedData ->
                patientsListAdapter.submitData(pagedData)
            }
        }
    }

    private fun setObserver() {
        //Search Patient
        assessmentViewModel.patientIdDetails.observe(this) { resourceData ->
            when (resourceData.state) {
                ResourceState.LOADING -> {
                    binding.pbSearchPatient.visibility = View.VISIBLE
                }
                ResourceState.ERROR -> {
                    binding.pbSearchPatient.visibility = View.GONE
                }
                ResourceState.SUCCESS -> {
                    binding.pbSearchPatient.visibility = View.GONE
                    searchPatientResp(resourceData)
                }
            }
        }

        //Total Patients
        patientListViewModel.totalPatientCount.observe(this) {
            binding.tvTotalPatients.apply {
                totalPatientsFound = it
                text = "$totalPatientsFound Patients"
            }
        }

        patientListViewModel.patientVisitResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                    binding.pbSearchPatient.visibility = View.VISIBLE
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    binding.pbSearchPatient.visibility = View.GONE
                    resourceState?.message?.let { message ->
                        showErrorDialogue(getString(R.string.error),message, false, {})
                    }
                }
                ResourceState.SUCCESS -> {
                    binding.pbSearchPatient.visibility = View.GONE
                    resourceState.data?.let { patientDetails ->
                        startNewReviewActivity(patientDetails)
                    }
                    hideLoading()
                }
            }
        }
    }

    private fun searchPatientResp(resourceData: Resource<PatientDetailsModel>?) {
        resourceData?.data?.let { searchResponse ->
            if (searchResponse.message.isNullOrBlank()) {
                with(binding.includePatientItem) {
                    searchResponse.first_name?.let { fName ->
                        val text =
                            StringConverter.appendTexts(firstText = fName, searchResponse.last_name)
                        tvCardPatientName.text = StringConverter.appendTexts(
                            firstText = text,
                            "${searchResponse.age?.toInt()}",
                            CommonUtils.getGenderConstant(searchResponse.gender),
                            separator = "-"
                        )
                    }
                    tvCardNationalID.text = searchResponse.national_id
                    tvCardPatientID.text = searchResponse.program_id ?: "-"
                }
                showSearchPatientList(true)
            } else {
                binding.tvNoPatientsFound.text = searchResponse.message
                showSearchPatientList(null)
            }
            binding.includePatientItem.cardPatient.safeClickListener {
            }
        }
    }

    private fun showSearchPatientList(isSearchPatientList: Boolean?) {
        if (isSearchPatientList == null) {
            with(binding) {
                tvNoPatientsFound.visibility = View.VISIBLE
                rvPatientsList.visibility = View.GONE
                clSearchPatient.visibility = View.GONE
                tvTotalPatients.text = "No Patient Found"
            }
        } else {
            with(binding) {
                tvNoPatientsFound.visibility = View.GONE
                rvPatientsList.visibility = if (isSearchPatientList) View.GONE else View.VISIBLE
                clSearchPatient.visibility = if (isSearchPatientList) View.VISIBLE else View.GONE
                tvTotalPatients.text =
                    if (isSearchPatientList) "1 Patient" else "$totalPatientsFound Patients"
            }
        }
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.btnSearch -> {
                hideKeyboard(v)
                if (!binding.etPatientSearch.text.isNullOrBlank())
                    assessmentViewModel.searchPatient(binding.etPatientSearch.text.toString(), true)
                else {
                    if (assessmentViewModel.isMyPatientMedicalReview) {
                        showSearchPatientList(false)
                    } else {
                        showSearchPatientList(null)
                    }
                }
            }
        }
    }

    override fun onSelectedPatient(item: SearchResponse) {
        createPatientVisit(item.is_initial_review, item._id)
    }

    private fun createPatientVisit(isInitialReview: Boolean, id: String?) {
        id?.let { patient_track_id ->
            SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
                patientListViewModel.createPatientVisit(
                    MedicalReviewBaseRequest(patient_track_id, siteEntity.tenantId),
                    isInitialReview,
                    patient_track_id
                )
            }
        }
    }

    open fun startNewReviewActivity(details: PatientDetails) {
        if (details.isInitialReview) {
            val intent = Intent(this, ContinuousMedicalReviewBaseActivity::class.java)
            intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
            intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
            startActivity(intent)
        } else {
            val intent = Intent(this, MedicalReviewBaseActivity::class.java)
            intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
            intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
            startActivity(intent)
        }
    }
}

interface GetPatientsCount {
    fun patientsCount(count: String)
}

interface PatientSelectionListener {
    fun onSelectedPatient(item: SearchResponse)
}