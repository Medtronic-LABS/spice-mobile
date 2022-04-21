package com.mdtlabs.ncd.ui

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.paging.LoadState
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.hideKeyboard
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.MedicalReviewBaseRequest
import com.mdtlabs.ncd.data.model.PatientDetails
import com.mdtlabs.ncd.data.model.SearchResponse
import com.mdtlabs.ncd.databinding.ActivityAdvancedSearchBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.assessment.AssessmentViewModel
import com.mdtlabs.ncd.ui.enrollment.viewmodel.PatientListViewModel
import com.mdtlabs.ncd.ui.medicalreview.ContinuousMedicalReviewBaseActivity
import com.mdtlabs.ncd.ui.medicalreview.MedicalReviewBaseActivity
import com.mdtlabs.ncd.ui.medicalreview.PatientSelectionListener
import com.mdtlabs.ncd.ui.medicalreview.adapter.PatientsListAdapter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

open class AdvancedSearchActivity : BaseActivity(), View.OnClickListener, PatientSelectionListener {

    private lateinit var binding: ActivityAdvancedSearchBinding

    val patientListViewModel: PatientListViewModel by viewModels()
    val assessmentViewModel: AssessmentViewModel by viewModels()

    private lateinit var patientsListAdapter: PatientsListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdvancedSearchBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            title = "Search Patient",
            isToolbarVisible = true,
            isBackVisible = true
        )
        getIntentValues()
        initView()
        setListeners()
        setPatientListAdapter()
        if (assessmentViewModel.isMyPatientMedicalReview) {
            fetchPatientsList()
        }
        setObserver()
    }

    private fun getIntentValues() {
        patientListViewModel.menuInfo = intent.getStringExtra(IntentConstants.homeMenuID) ?: ""
        patientListViewModel.cvd_risk_score = intent.getIntExtra(
            IntentConstants.IntentCvdRiskScore,
            -1
        )
        patientListViewModel.last_review_date =
            intent.getStringExtra(IntentConstants.IntentLastReviewDate) ?: ""
    }

    private fun setObserver() {
        patientListViewModel.totalPatientCount.observe(this) {
            updatePatientsCount(it)
        }
        patientListViewModel.advancedPatientsCount.observe(this) {
            updatePatientsCount(it)
        }
        patientListViewModel.patientVisitResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { patientDetails ->
                        startNewReviewActivity(patientDetails)
                    }
                }
            }
        }
    }

    private fun updatePatientsCount(count: String) {
        binding.tvPatientCount.apply {
            val totPatients = count.toInt()
            val helpTxt =
                if (totPatients == 0) "No Patients Found" else if (totPatients > 1) "$totPatients Patients Found" else "1 Patient Found"
            text = helpTxt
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

    private fun fetchPatientsList() {
        lifecycleScope.launch {
            patientListViewModel.patients.collectLatest { pagedData ->
                patientsListAdapter.submitData(pagedData)
            }
        }
    }

    open fun initView() {
        assessmentViewModel.isMyPatientMedicalReview =
            intent.getBooleanExtra(DefinedParams.IS_MY_PATIENT, false)

        val tabletSize = resources.getBoolean(R.bool.isLargeTablet)
        if (tabletSize) {
            patientListViewModel.spanCount = DefinedParams.span_count_3
        } else {
            patientListViewModel.spanCount = DefinedParams.span_count_1
        }
    }

    private fun setListeners() {
        binding.llAdvancedSearch.setOnClickListener(this)
        binding.btnCancel.setOnClickListener(this)
        binding.btnSearch.setOnClickListener(this)
        binding.btnAdvancedSearch.setOnClickListener(this)

        binding.etPatientSearch.addTextChangedListener(searchListener)
        binding.etFirstName.addTextChangedListener(advancedSearchListener)
        binding.etLastName.addTextChangedListener(advancedSearchListener)
        binding.etMobileNumber.addTextChangedListener(advancedSearchListener)

        binding.etMobileNumber.addTextChangedListener(advancedSearchListener)
        binding.etMobileNumber.addTextChangedListener(advancedSearchListener)
    }

    private fun setPatientListAdapter() {
        patientsListAdapter = PatientsListAdapter(this)
        binding.rvPatientsList.apply {
            layoutManager =
                GridLayoutManager(this@AdvancedSearchActivity, patientListViewModel.spanCount)
            adapter = patientsListAdapter
        }
        patientsListAdapter.addLoadStateListener {
            val isLoading = it.refresh is LoadState.Loading
            if (isLoading)
                showLoading()
            else
                hideLoading()
        }
        patientsListAdapter.registerAdapterDataObserver(adapterListener)
    }

    private val adapterListener = object : RecyclerView.AdapterDataObserver() {
        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            super.onItemRangeInserted(positionStart, itemCount)
            checkListSize()
        }

        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
            super.onItemRangeRemoved(positionStart, itemCount)
            checkListSize()
        }
    }

    private fun checkListSize() {
        binding.tvNoPatientsFound.visibility =
            if (patientsListAdapter.itemCount > 0) View.GONE else View.VISIBLE
        binding.rvPatientsList.visibility =
            if (patientsListAdapter.itemCount > 0) View.VISIBLE else View.GONE
    }

    override fun onClick(v: View?) {
        when (v) {
            binding.llAdvancedSearch -> {
                if (binding.clAdvancedSearch.visibility == View.GONE) {
                    binding.etPatientSearch.text?.clear()
                    binding.btnSearch.isEnabled = false
                    binding.clAdvancedSearch.visibility = View.VISIBLE
                    rotateArrow180f()
                } else {
                    binding.clAdvancedSearch.visibility = View.GONE
                    rotateArrow0f()
                }
            }
            binding.btnCancel -> {
                hideKeyboard(v)
                binding.llAdvancedSearch.visibility = View.VISIBLE
                binding.clAdvancedSearch.visibility = View.GONE
                binding.etFirstName.text?.clear()
                binding.etLastName.text?.clear()
                binding.etMobileNumber.text?.clear()
                binding.etPatientSearch.isEnabled = true
                rotateArrow0f()
            }
            binding.btnSearch -> {
                hideKeyboard(v)
                patientsListAdapter.refresh()
                lifecycleScope.launch {
                    patientListViewModel.patientSearch.collectLatest { pagedData ->
                        patientsListAdapter.submitData(pagedData)
                    }
                }
            }
            binding.btnAdvancedSearch -> {
                hideKeyboard(v)
                patientsListAdapter.refresh()
                lifecycleScope.launch {
                    patientListViewModel.advancedSearch.collectLatest { pagedData ->
                        patientsListAdapter.submitData(pagedData)
                    }
                }
                binding.clAdvancedSearch.visibility = View.GONE
                rotateArrow0f()
            }
        }
    }

    private fun rotateArrow180f() {
        val ivArrow = ObjectAnimator.ofFloat(binding.ivArrow, "rotation", 0f, 180f)
        ivArrow.start()
    }

    private fun rotateArrow0f() {
        val ivArrow = ObjectAnimator.ofFloat(binding.ivArrow, "rotation", 180f, 0f)
        ivArrow.start()
    }

    private val searchListener = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
        }

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            binding.btnSearch.isEnabled = s?.count() ?: 0 > 0
            patientListViewModel.searchPatientId = s.toString()
        }

        override fun afterTextChanged(s: Editable?) {
        }
    }

    private val advancedSearchListener = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
        }

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            patientListViewModel.apply {
                binding.let {
                    firstName = it.etFirstName.text.toString()
                    lastName = it.etLastName.text.toString()
                    mobileNumber = it.etMobileNumber.text.toString()
                }
            }
            enableAdvanceSearch()
        }

        override fun afterTextChanged(s: Editable?) {
        }
    }

    private fun enableAdvanceSearch() {
        val isValidInput: Boolean =
            binding.etFirstName.text?.isNotEmpty() == true || binding.etLastName.text?.isNotEmpty() == true || binding.etMobileNumber.text?.isNotEmpty() == true
        binding.btnAdvancedSearch.isEnabled = isValidInput
    }
}