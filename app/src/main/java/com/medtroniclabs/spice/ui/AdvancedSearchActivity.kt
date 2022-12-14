package com.medtroniclabs.spice.ui

import android.animation.ObjectAnimator
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.recyclerview.widget.GridLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.appextensions.hideKeyboard
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.Filters
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.MedicalReviewBaseRequest
import com.medtroniclabs.spice.data.model.PatientDetails
import com.medtroniclabs.spice.data.model.SearchResponse
import com.medtroniclabs.spice.databinding.ActivityAdvancedSearchBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.assessment.AssessmentHolderActivity
import com.medtroniclabs.spice.ui.assessment.AssessmentViewModel
import com.medtroniclabs.spice.ui.enrollment.viewmodel.PatientListViewModel
import com.medtroniclabs.spice.ui.medicalreview.ContinuousMedicalReviewBaseActivity
import com.medtroniclabs.spice.ui.medicalreview.MedicalReviewBaseActivity
import com.medtroniclabs.spice.ui.medicalreview.PatientSelectionListener
import com.medtroniclabs.spice.ui.medicalreview.adapter.PatientsListAdapter
import com.medtroniclabs.spice.ui.medicalreview.dialog.FilterDialog
import com.medtroniclabs.spice.ui.medicalreview.nutritionist.NutritionistActivity
import com.medtroniclabs.spice.ui.medicalreview.pharamcist.PrescriptionRefillActivity
import com.medtroniclabs.spice.ui.patientedit.PatientEditActivity
import com.medtroniclabs.spice.ui.screening.GeneralDetailsActivity
import com.medtroniclabs.spice.ui.screening.TermsAndConditionActivity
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
            title = getString(R.string.search_patient),
            isToolbarVisible = true,
            homeAndBackVisibility = Pair(true, true)
        )
        Filters.reset()
        getIntentValues()
        initView()
        setListeners()
        setPatientListAdapter()
        setObserver()
    }

    private fun getIntentValues() {
        val redRisk = intent.getIntExtra(IntentConstants.ISREDRISKPATIENT, 1)
        if (redRisk != 1) {
            patientListViewModel.isRedRiskPatient = redRisk
        }
        patientListViewModel.menuInfo = intent.getStringExtra(IntentConstants.homeMenuID) ?: ""
        patientListViewModel.cvd_risk_score =
            intent.getIntExtra(IntentConstants.IntentCvdRiskScore, -1)
        if (intent.getIntExtra(IntentConstants.IntentNextMedicalReviewDate, 0) != 0) {
            patientListViewModel.last_review_date =
                intent.getIntExtra(IntentConstants.IntentNextMedicalReviewDate, 1)
        } else {
            patientListViewModel.last_review_date = null
        }
        patientListViewModel.origin = intent.getStringExtra(DefinedParams.Origin) ?: ""
        patientListViewModel.isSiteBasedSearch =
            intent.getBooleanExtra(DefinedParams.Site_Based_Search, true)
        val fromAssessment = intent.getBooleanExtra(DefinedParams.fromAssessment, false)
        if (fromAssessment) {
            patientListViewModel.operating_unit =
                SecuredPreference.getString(SecuredPreference.EnvironmentKey.OPERATING_UNIT.name)
        }
    }

    private fun setObserver() {
        patientListViewModel.filterData.observe(this) { filterData ->
            if (filterData){
                if (binding.btnSearch.isEnabled || binding.btnAdvancedSearch.isEnabled)
                    searchPatient()
                else
                    fetchPatientsList()
            }
            setSortFilterCount()
        }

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
                    resourceState?.message?.let { message ->
                        showErrorDialogue(getString(R.string.error), message, isNegativeButtonNeed = false){}
                    }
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

    private fun setSortFilterCount() {
        if (Filters.countSort() > 0)
            binding.llSortFilter.btnSort.text =
                getString(R.string.sort, " (${Filters.countSort()})")
        else
            binding.llSortFilter.btnSort.text = getString(R.string.sort, "")


        if (Filters.countFilter() > 0)
            binding.llSortFilter.btnFilter.text =
                getString(R.string.filter, " (${Filters.countFilter()})")
        else
            binding.llSortFilter.btnFilter.text = getString(R.string.filter, "")
    }

    private fun updatePatientsCount(count: String) {
        binding.tvPatientCount.apply {
            val totPatients = count.toInt()
            if (totPatients == 0) {
                visibility = View.GONE
                checkListSize(false)
            } else {
                visibility = View.VISIBLE
                text =
                    if (totPatients > 1) "$totPatients Patients Found" else getString(R.string.one_patient_found)
                checkListSize(true)
            }
        }
    }

    override fun onSelectedPatient(item: SearchResponse) {
        when (patientListViewModel.origin) {
            DefinedParams.Enrolment -> {
                if (item.patientStatus.equals(DefinedParams.ENROLLED, true)) {
                    val programId = item.programId ?: ""
                    val errorMsg: String = if (programId.isNotEmpty())
                        getString(R.string.patient_already_enrolled_with_program_id) + item.programId
                    else
                        getString(R.string.patient_already_enrolled)
                    val builder = AlertDialog.Builder(this)
                    builder.setTitle(null)
                    builder.setMessage(errorMsg)
                    builder.setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                        dialog.dismiss()
                    }
                    builder.show()
                } else {
                    val intent = Intent(this, TermsAndConditionActivity::class.java)
                    intent.putExtra(IntentConstants.IntentEnrollment, true)
                    intent.putExtra(DefinedParams.Patient_Id, item._id)
                    intent.putExtra(DefinedParams.Screening_Id, item.screeningId)
                    startActivity(intent)
                }
            }
            DefinedParams.Assessment -> {
                val intent = Intent(this, AssessmentHolderActivity::class.java)
                intent.putExtra(DefinedParams.Patient_Id, item._id)
                startActivity(intent)
            }
            DefinedParams.MedicalReview, DefinedParams.Patients -> {
                createPatientVisit(item.isInitialReview, item._id)
            }
            DefinedParams.Refill, DefinedParams.LifeStyle, UIConstants.investigation -> {
                createPatientVisit(item.isInitialReview, item._id)
            }
            DefinedParams.PatientEdit -> {
                val intent = Intent(this, PatientEditActivity::class.java)
                intent.putExtra(DefinedParams.Patient_Id, item.patientId)
                intent.putExtra(DefinedParams.patient_track_id, item._id)
                startActivity(intent)
            }
        }
    }

    private fun createPatientVisit(isInitialReview: Boolean, id: String?) {
        id?.let { patientTrackId ->
            SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
                patientListViewModel.createPatientVisit(
                    MedicalReviewBaseRequest(patientTrackId, siteEntity.tenantId.toString()),
                    isInitialReview,
                    patientTrackId
                )
            }
        }
    }

    open fun startNewReviewActivity(details: PatientDetails) {
        when {
            patientListViewModel.origin == DefinedParams.Patients && CommonUtils.isNurse() -> {
                val intent = Intent(this, ContinuousMedicalReviewBaseActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
                intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
                intent.putExtra(DefinedParams.Origin, patientListViewModel.origin)
                startActivity(intent)
            }
            patientListViewModel.origin == DefinedParams.Refill -> {
                val intent = Intent(this, PrescriptionRefillActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
                intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
                startActivity(intent)
            }
            patientListViewModel.origin == DefinedParams.LifeStyle -> {
                val intent = Intent(this, NutritionistActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
                intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
                startActivity(intent)
            }
            details.isInitialReview -> {
                if (patientListViewModel.origin == DefinedParams.MedicalReview) {
                    val intent = Intent(this, MedicalReviewBaseActivity::class.java)
                    intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
                    intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
                    intent.putExtra(IntentConstants.ShowContinuousMedicalReview, true)
                    intent.putExtra(DefinedParams.Origin, patientListViewModel.origin)
                    startActivity(intent)
                } else {
                    val intent = Intent(this, ContinuousMedicalReviewBaseActivity::class.java)
                    intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
                    intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
                    intent.putExtra(DefinedParams.Origin, patientListViewModel.origin)
                    startActivity(intent)
                }
            }
            else -> {
                val intent = Intent(this, MedicalReviewBaseActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, details.patientID)
                intent.putExtra(IntentConstants.IntentVisitId, details.visitID)
                intent.putExtra(DefinedParams.Origin, patientListViewModel.origin)
                startActivity(intent)
            }
        }
    }

    private fun fetchPatientsList() {
        patientsListAdapter.submitData(lifecycle, PagingData.empty())
        lifecycleScope.launch {
            patientListViewModel.patients.collectLatest { pagedData ->
                patientsListAdapter.submitData(pagedData)
            }
        }
    }

    open fun initView() {
        val tabletSize =
            resources.getBoolean(R.bool.isLargeTablet) || resources.getBoolean(R.bool.isTablet)
        if (tabletSize) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
            patientListViewModel.spanCount = DefinedParams.span_count_3
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            patientListViewModel.spanCount = DefinedParams.span_count_1
        }
    }

    private fun setListeners() {
        binding.llAdvancedSearch.safeClickListener(this)
        binding.btnCancel.safeClickListener(this)
        binding.btnSearch.safeClickListener(this)
        binding.btnAdvancedSearch.safeClickListener(this)
        binding.llSortFilter.btnFilter.safeClickListener(this)
        binding.llSortFilter.btnSort.safeClickListener(this)

        binding.etPatientSearch.addTextChangedListener(searchListener)
        binding.etFirstName.addTextChangedListener(advancedSearchListener)
        binding.etLastName.addTextChangedListener(advancedSearchListener)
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
            binding.pbLoadMore.visibility =
                if (it.append is LoadState.Loading) View.VISIBLE else View.GONE
        }
    }

    private fun checkListSize(hasPatients: Boolean) {
        binding.btnEnrol.visibility = View.GONE
        binding.btnScreening.visibility = View.GONE

        binding.tvNoPatientsFound.visibility =
            if (hasPatients) View.GONE else View.VISIBLE
        binding.rvPatientsList.visibility =
            if (hasPatients) View.VISIBLE else View.GONE
        binding.llSortFilter.root.visibility =
            if (showSortFilter(hasPatients)) View.VISIBLE else View.GONE

        if (hasPatients) {
            binding.clAdvancedSearch.visibility = View.GONE
            rotateArrow0f()
        } else {
            if (patientListViewModel.origin == DefinedParams.Enrolment) {
                binding.tvNoPatientsFound.text = getString(R.string.no_patient_found)
                binding.btnEnrol.visibility = View.VISIBLE
                binding.btnEnrol.safeClickListener(this)
                binding.btnScreening.visibility = View.GONE
            } else {
                binding.tvNoPatientsFound.text = getString(R.string.screening_after_search)
                if (patientListViewModel.origin == DefinedParams.Assessment) {
                    binding.btnScreening.visibility = View.VISIBLE
                    binding.btnScreening.safeClickListener(this)
                    binding.btnEnrol.visibility = View.GONE
                }
            }
        }
    }

    override fun onClick(v: View?) {
        when (v) {
            binding.llAdvancedSearch -> {
                if (binding.clAdvancedSearch.visibility == View.GONE) {
                    binding.clAdvancedSearch.visibility = View.VISIBLE
                    rotateArrow180f()
                    clearIdSearch()
                } else {
                    binding.clAdvancedSearch.visibility = View.GONE
                    rotateArrow0f()
                }
            }
            binding.btnCancel -> {
                hideKeyboard(v)
                binding.llAdvancedSearch.visibility = View.VISIBLE
                binding.clAdvancedSearch.visibility = View.GONE
                rotateArrow0f()
                clearAdvancedSearch()
            }
            binding.btnSearch -> {
                hideKeyboard(v)
                logFbEvent()
                if (connectivityManager.isNetworkAvailable()) {
                    if (binding.clAdvancedSearch.visibility == View.VISIBLE)
                        binding.btnCancel.performClick()
                    patientListViewModel.searchPatientId =
                        binding.etPatientSearch.text?.trim().toString()
                    searchPatient()
                    clearAdvancedSearch()
                } else {
                    showErrorDialogue(
                        getString(R.string.error),
                        UIConstants.noInternetMessage,
                        isNegativeButtonNeed = false,
                        ){}
                }
            }
            binding.btnAdvancedSearch -> {
                hideKeyboard(v)
                logFbEvent()
                if (connectivityManager.isNetworkAvailable()) {
                    saveInputs()
                    searchPatient()
                    clearIdSearch()
                } else {
                    showErrorDialogue(
                        getString(R.string.error),
                        UIConstants.noInternetMessage,
                        isNegativeButtonNeed = false,
                        ){}
                }
            }
            binding.btnEnrol -> {
                val intent = Intent(this, TermsAndConditionActivity::class.java)
                intent.putExtra(IntentConstants.IntentEnrollment, true)
                intent.putExtra(IntentConstants.isFromDirectEnrollment, true)
                startActivity(intent)
            }
            binding.btnScreening -> {
                val intent = Intent(this, GeneralDetailsActivity::class.java)
                intent.putExtra(IntentConstants.IntentScreening, true)
                startActivity(intent)
            }
            binding.llSortFilter.btnFilter -> {
                FilterDialog.newInstance().show(supportFragmentManager, FilterDialog.TAG)
            }
            binding.llSortFilter.btnSort -> {
                SortingDialogFragment.newInstance()
                    .show(supportFragmentManager, SortingDialogFragment.TAG)
            }
        }
    }

    private fun logFbEvent() {
        when (patientListViewModel.origin) {
            DefinedParams.Patients -> logFirebaseEvent(FirebaseEventConstants.mp_search)
            DefinedParams.MedicalReview -> logFirebaseEvent(FirebaseEventConstants.mr_search)
        }
    }

    private fun clearAdvancedSearch() {
        binding.etFirstName.text?.clear()
        binding.etLastName.text?.clear()
        binding.etMobileNumber.text?.clear()
        binding.etPatientSearch.isEnabled = true
    }

    private fun clearIdSearch() {
        binding.etPatientSearch.text?.clear()
        binding.btnSearch.isEnabled = false
    }

    private fun searchPatient() {
        patientsListAdapter.refresh()
        lifecycleScope.launch {
            patientListViewModel.patientSearch.collectLatest { pagedData ->
                patientsListAdapter.submitData(pagedData)
            }
        }
    }

    private fun saveInputs() {
        patientListViewModel.apply {
            binding.let {
                searchPatientId = ""
                firstName = it.etFirstName.text?.trim().toString()
                lastName = it.etLastName.text?.trim().toString()
                mobileNumber = it.etMobileNumber.text?.trim().toString()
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
            /**
             * this method is not used
             */
        }

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            /**
             * this method is not used
             */
        }

        override fun afterTextChanged(s: Editable?) {
            binding.btnSearch.isEnabled = (s?.count() ?: 0) > 0
        }
    }

    private val advancedSearchListener = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            /**
             * this method is not used
             */
        }

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            /**
             * this method is not used
             */
        }

        override fun afterTextChanged(s: Editable?) {
            enableAdvanceSearch()
        }
    }

    private fun enableAdvanceSearch() {
        val isValidInput: Boolean =
            binding.etFirstName.text?.isNotEmpty() == true || binding.etLastName.text?.isNotEmpty() == true || binding.etMobileNumber.text?.isNotEmpty() == true
        binding.btnAdvancedSearch.isEnabled = isValidInput
    }

    override fun onResume() {
        super.onResume()
        clearIdSearch()
        clearAdvancedSearch()
        setSortFilterCount()
        patientsListAdapter.submitData(lifecycle, PagingData.empty())
        binding.tvPatientCount.visibility = View.GONE
        patientListViewModel.isFromEnrollment =
            intent.getBooleanExtra(DefinedParams.IsFromEnrollment, false)
        if (patientListViewModel.isPatientListRequired()) {
            fetchPatientsList()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Filters.reset()
    }

    private fun showSortFilter(hasPatients: Boolean): Boolean {
        val havePermission = patientListViewModel.origin == DefinedParams.Patients &&
                (SecuredPreference.getSelectedSiteEntity()?.role == RoleConstant.PROVIDER || SecuredPreference.getSelectedSiteEntity()?.role == RoleConstant.PHYSICIAN_PRESCRIBER)
        return if (havePermission) {
            val hasSortFilter = Filters.countSort() > 0 || Filters.countFilter() > 0
            val isSearch = binding.btnSearch.isEnabled || binding.btnAdvancedSearch.isEnabled
            val hideSortFilterLayout = isSearch && !hasSortFilter && !hasPatients
            !hideSortFilterLayout
        } else
            false
    }
}