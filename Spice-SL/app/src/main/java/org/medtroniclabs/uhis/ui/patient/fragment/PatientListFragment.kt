package org.medtroniclabs.uhis.ui.patient.fragment

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.TextView.OnEditorActionListener
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.recyclerview.widget.GridLayoutManager
import com.google.gson.Gson
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.common.qrscanner.QRScanContract
import org.medtroniclabs.uhis.common.qrscanner.QRScanResult
import org.medtroniclabs.uhis.common.qrscanner.QRScannerActivity
import org.medtroniclabs.uhis.data.model.FilterModel
import org.medtroniclabs.uhis.data.model.PatientDetails
import org.medtroniclabs.uhis.data.model.PatientListResModel
import org.medtroniclabs.uhis.data.model.SortModel
import org.medtroniclabs.uhis.databinding.FragmentPatientListBinding
import org.medtroniclabs.uhis.databinding.ItemUpazilaHeaderBinding
import org.medtroniclabs.uhis.databinding.ItemUpazilaOptionBinding
import org.medtroniclabs.uhis.databinding.PopupUpazilaListBinding
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.followup.fragment.PatientDetailHistoryDialogFragment
import org.medtroniclabs.uhis.ui.patient.CallRegisterInterface
import org.medtroniclabs.uhis.ui.patient.EnrollmentFormBuilderActivity
import org.medtroniclabs.uhis.ui.patient.FilterSortInterface
import org.medtroniclabs.uhis.ui.patient.IntentConstants
import org.medtroniclabs.uhis.ui.patient.NurseMedicalReviewActivity
import org.medtroniclabs.uhis.ui.patient.PatientSelectionListener
import org.medtroniclabs.uhis.ui.patient.PrescriptionRefillActivity
import org.medtroniclabs.uhis.ui.patient.TermsAndConditionActivity
import org.medtroniclabs.uhis.ui.patient.UIConstants
import org.medtroniclabs.uhis.ui.patient.adapter.PatientsListAdapter
import org.medtroniclabs.uhis.ui.patient.util.NCDMRUtil
import org.medtroniclabs.uhis.ui.patient.viewmodel.PatientListViewModel
import org.medtroniclabs.uhis.ui.pharmacist.activity.NCDPharmacistActivity
import timber.log.Timber
import org.medtroniclabs.uhis.common.DefinedParams as CommonDefinedParams

@AndroidEntryPoint
class PatientListFragment : BaseFragment<FragmentPatientListBinding>(), PatientSelectionListener, CallRegisterInterface, FilterSortInterface {
    private val activityVm: PatientListViewModel by activityViewModels()

    /**
     * This tab's view model, and with it the tab's Paging cache (`patientsDataSource`, which is
     * `cachedIn(viewModelScope)`). Deliberately fragment-scoped: several of its LiveData are
     * one-shot events rather than state, and dying with the fragment is what stops a rebuilt page
     * replaying them. The Activity instead keeps every Tele Support page alive via
     * `offscreenPageLimit`, so the cache survives a tab switch without outliving the fragment.
     *
     * Shared list-cache version lives on [activityVm] (`listCacheVersion` /
     * `invalidateAllTabs()`), not here — see those docs on [PatientListViewModel].
     */
    private val fragmentVm: PatientListViewModel by viewModels()
    private lateinit var patientsListAdapter: PatientsListAdapter
    private var dialerOpened = false
    private var shouldShowPatientHistory = false

    companion object {
        const val TAG = "PatientListFragment"

        private const val ORIGIN = "ORIGIN"
        private const val SELECTED_TAB = "SELECTED_TAB"

        fun newInstance(
            origin: String,
            selectedTab: String,
        ): PatientListFragment {
            val args = Bundle()
            args.putString(ORIGIN, origin)
            args.putString(SELECTED_TAB, selectedTab)
            val fragment = PatientListFragment()
            fragment.arguments = args
            return fragment
        }
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentPatientListBinding = FragmentPatientListBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        initView()
        setListeners()
        setObserver()
        // For followup callPatientsAPI() is getting called in onResume
        if (!isFollowUp()) {
            callPatientsAPI()
        }
    }

    fun initView() {
        binding.llExactSearch.btnSearch.isEnabled = false

        fragmentVm.apply {
            requireArguments().let {
                it.getString(ORIGIN)?.let { keyOrigin ->
                    origin = keyOrigin
                }
                it.getString(SELECTED_TAB)?.let { keySelectedTab ->
                    followUpType = keySelectedTab.uppercase().replace(" ", "_")
                }
            }
        }

        binding.btnEnrol.visibility = handleRegistrationBtnVisibility(fragmentVm.origin == UIConstants.ENROLLMENT_UNIQUE_ID)

        binding.llExactSearch.qrSearchGrp.visibility = if (isFollowUp()) View.GONE else View.VISIBLE

        fragmentVm.eventName = when (fragmentVm.origin) {
            MenuConstants.MY_PATIENTS_MENU_ID -> {
                AnalyticsDefinedParams.MY_PATIENTS_SCREEN
            }

            MenuConstants.ENROLLMENT -> {
                AnalyticsDefinedParams.REGISTRATION_SCREEN
            }

            MenuConstants.DISPENSE -> {
                AnalyticsDefinedParams.DISPENSE_SEARCH_SCREEN
            }

            UIConstants.FOLLOW_UP -> {
                "${AnalyticsDefinedParams.TELE_SUPPORT_SCREEN} ${fragmentVm.followUpType}"
            }

            else -> {
                ""
            }
        }

        initUpazilaSelector()
    }

    override fun onResume() {
        super.onResume()

        fragmentVm.filter = activityVm.filter

        dialerOpened = false // Reset so next event can open dialer
        if (fragmentVm.isCallRegistered.value == true && isVisible) {
            fragmentVm.isCallRegistered.postValue(false)
        }
        if (isFollowUp()) {
            // Search is cleared on every resume; if this tab had a search, drop only this tab's
            // cache so we reload the full list instead of keeping search results with an empty box.
            // Search is per-tab state, so sibling tabs keep their caches.
            val hadSearch = fragmentVm.searchPatientId.isNotBlank()
            // Reset the field state before the text: clearing the box fires the search
            // TextWatcher, and its "had a search" guard must already be false so it does not
            // start a second reload on top of the one below.
            fragmentVm.searchPatientId = ""
            binding.llExactSearch.etPatientSearch.text
                ?.clear()
            if (hadSearch) {
                fragmentVm.hasLoadedList = false
            }
            // Reuse this tab's list when it has loaded once and shared state (filter / call-result /
            // Screened patientType) has not changed since — i.e. loadedListVersion still matches
            // activityVm.listCacheVersion. Otherwise refetch.
            val cacheValid = fragmentVm.hasLoadedList &&
                fragmentVm.loadedListVersion == activityVm.listCacheVersion
            if (!cacheValid) {
                callPatientsAPI()
            } else if (fragmentVm.isCallRegistered.value == true && isVisible) {
                // Return from dialer with a valid list cache: skip full reload, but still check
                // pending call-register so Call Results can show (isCallRegistered cleared below).
                getPatientCallRegister()
            }
        } else {
            binding.llExactSearch.etPatientSearch.text
                ?.clear()
            fragmentVm.searchPatientId = ""
        }
    }

    /**
     * Tele Support tabs share one Activity loader, so only the selected tab may show or hide it;
     * otherwise a background page finishing would blank the visible tab's spinner.
     * Deliberately keyed on the selected tab rather than [isResumed]: a response that lands while
     * the Activity is paused must still hide the loader, or it stays stranded over the screen.
     */
    private fun ownsSharedLoader(): Boolean =
        !isFollowUp() ||
            activityVm.selectedNavTab?.uppercase()?.replace(" ", "_") == fragmentVm.followUpType

    override fun showLoading() {
        if (!ownsSharedLoader()) return
        super.showLoading()
    }

    override fun hideLoading() {
        if (!ownsSharedLoader()) return
        super.hideLoading()
    }

    private fun setListeners() {
        binding.llExactSearch.apply {
            etPatientSearch.addTextChangedListener(searchListener)
            etPatientSearch.setOnEditorActionListener(searchImeListener)
            ivQRSearch.safeClickListener(clickListener)
            btnSearch.safeClickListener(clickListener)
        }
        binding.llSortFilter.apply {
            btnFilter.safeClickListener(clickListener)
            btnSort.safeClickListener(clickListener)
        }
        binding.apply {
            btnEnrol.safeClickListener(clickListener)
            btnScreening.safeClickListener(clickListener)
        }
        setPatientListAdapter()
    }

    private val searchImeListener = object : OnEditorActionListener {
        override fun onEditorAction(
            v: TextView?,
            actionId: Int,
            event: KeyEvent?,
        ): Boolean {
            if (actionId == EditorInfo.IME_ACTION_SEARCH && binding.llExactSearch.btnSearch.isEnabled) {
                binding.llExactSearch.btnSearch.performClick()
                return true
            }
            return false
        }
    }

    private val searchListener = object : TextWatcher {
        override fun beforeTextChanged(
            s: CharSequence?,
            start: Int,
            count: Int,
            after: Int,
        ) {
        }

        override fun onTextChanged(
            s: CharSequence?,
            start: Int,
            before: Int,
            count: Int,
        ) {
        }

        override fun afterTextChanged(s: Editable?) {
            if (fragmentVm.isOfflineEnabled || fragmentVm.isBangladesh) {
                val hasString = (s?.trim()?.count() ?: 0) > 0
                binding.llExactSearch.btnSearch.isEnabled = hasString
                if (!hasString && fragmentVm.searchPatientId.isNotEmpty()) {
                    fragmentVm.searchPatientId = ""
                    if (fragmentVm.isPatientListRequired()) {
                        networkAvailability()
                    } else {
                        fragmentVm.totalPatientCount.postValue("0")
                        patientsListAdapter.submitData(lifecycle, PagingData.empty())
                    }
                }
            } else {
                binding.llExactSearch.btnSearch.isEnabled = (s?.trim()?.count() ?: 0) > 0
            }
        }
    }

    private fun setPatientListAdapter() {
        patientsListAdapter = PatientsListAdapter(this, fragmentVm.origin, fragmentVm.followUpType)
        Timber.tag("bug_n_bug").d("Followup Type : ${fragmentVm.followUpType}")
        binding.rvPatientsList.apply {
            layoutManager = GridLayoutManager(requireContext(), activityVm.spanCount)
            adapter = patientsListAdapter
        }
        patientsListAdapter.addLoadStateListener {
            val isLoading = it.refresh is LoadState.Loading
            if (isLoading) {
                showLoading()
            } else {
                hideLoading()
            }
            binding.pbLoadMore.visibility =
                if (it.append is LoadState.Loading) View.VISIBLE else View.GONE
        }
    }

    private fun setObserver() {
        viewLifecycleOwner.lifecycleScope.launch {
            fragmentVm.patientsDataSource.collectLatest { pagedData ->
                patientsListAdapter.submitData(pagedData)
            }
        }

        fragmentVm.userUnionListResponse.observe(viewLifecycleOwner) {
            fragmentVm.refreshPatients()
        }
        activityVm.districtUpazilasLiveData.observe(viewLifecycleOwner) {
            updateUpazilaSelector()
        }
        fragmentVm.patientVisitResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }

                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState?.message?.let { message ->
                        (activity as BaseActivity).showErrorDialogue(
                            getString(R.string.error),
                            message,
                            isNegativeButtonNeed = false,
                        ) {}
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
        fragmentVm.totalPatientCount.observe(viewLifecycleOwner) {
            updatePatientsCount(it)
        }
        fragmentVm.registerCallResponse.observe(viewLifecycleOwner) { resourceState ->
            if (resourceState == null) return@observe
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }

                ResourceState.SUCCESS -> {
                    hideLoading()
                    fragmentVm.isCallRegistered.postValue(true)
                    resourceState.data?.phoneNumber?.let { phoneNumber ->
                        fragmentVm.setAnalyticsData(
                            eventName = "${AnalyticsDefinedParams.TELE_SUPPORT_CALL_BUTTON_TRIGGERED} ${fragmentVm.followUpType}",
                        )
                        fragmentVm.triggerDial(phoneNumber)
                    }
                }

                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.message?.let { message ->
                        (activity as BaseActivity).showErrorDialogue(
                            getString(R.string.error),
                            message,
                            isNegativeButtonNeed = false,
                        ) {}
                    }
                }
            }
            fragmentVm.registerCallResponse.value = null
        }
        fragmentVm.dialEvent.observe(viewLifecycleOwner) { event ->
            if (!dialerOpened) {
                event.getContentIfNotHandled()?.let { phoneNumber ->
                    val intent = Intent(Intent.ACTION_DIAL)
                    intent.data = "tel:$phoneNumber".toUri()
                    startActivity(intent)
                    dialerOpened = true
                }
            }
        }
        fragmentVm.getPatientRegisterResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }

                ResourceState.SUCCESS -> {
                    if (resourceState.data?.id != null) {
                        hideLoading()
                        val existingDialog = childFragmentManager.findFragmentByTag(CallResultsDialogFragment.TAG)
                        if (existingDialog == null) {
                            val callResultsDialogFragment = CallResultsDialogFragment.newInstance()
                            val bundle = Bundle()
                            val fullName = listOfNotNull(resourceState.data.firstName, resourceState.data.lastName).joinToString(" ")
                            bundle.putLong(CommonDefinedParams.id, resourceState.data.id)
                            bundle.putString(DefinedParams.NAME, fullName)
                            bundle.putLong(CommonDefinedParams.AGE, resourceState.data.age)
                            bundle.putString(CommonDefinedParams.GENDER, resourceState.data.gender)
                            bundle.putString(CommonDefinedParams.PHONE_NUMBER, resourceState.data.phoneNumber)
                            bundle.putString(CommonDefinedParams.CALL_TYPE, resourceState.data.callType)
                            bundle.putLong(CallResultsDialogFragment.ARG_PATIENT_TRACK_ID, resourceState.data.patientTrackId)
                            bundle.putString(CallResultsDialogFragment.ARG_ENCOUNTER_ID, resourceState.data.encounterId)
                            bundle.putString(CommonDefinedParams.PATIENT_HISTORY, getPatientHistoryDetail())
                            fragmentVm.callStartTime?.let { startTime ->
                                bundle.putLong(CommonDefinedParams.CALL_START_TIME, startTime)
                            }
                            bundle.putString(CallResultsDialogFragment.ARG_SELECTED_TAB, fragmentVm.followUpType)
                            callResultsDialogFragment.arguments = bundle
                            callResultsDialogFragment.show(childFragmentManager, CallResultsDialogFragment.TAG)
                        }
                    } else {
                        getPatients()
                    }
                }

                ResourceState.ERROR -> {
                    hideLoading()
                }
            }
        }

        fragmentVm.tcPatientDetailLiveData.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }

                ResourceState.SUCCESS -> {
                    if (shouldShowPatientHistory) {
                        hideLoading()
                        resourceState.data?.let {
                            val dialog = PatientDetailHistoryDialogFragment.newInstance(it)
                            dialog.show(childFragmentManager, PatientDetailHistoryDialogFragment::class.simpleName)
                        }
                    }
                }

                ResourceState.ERROR -> {
                    hideLoading()
                    Toast
                        .makeText(
                            requireContext(),
                            getString(R.string.something_went_wrong),
                            Toast.LENGTH_LONG,
                        ).show()
                }
            }
        }
    }

    private fun getPatientHistoryDetail(): String? {
        fragmentVm.tcPatientDetailLiveData.value?.data?.let {
            val listJson = Gson().toJson(it)
            return listJson
        }

        return null
    }

    private fun updatePatientsCount(count: String) {
        binding.tvPatientCount.apply {
            val totPatients = count.toInt()
            if (totPatients == 0) {
                visibility = View.GONE
                checkListSize(false)
            } else {
                // The patient count is currently incorrect across affected roles/tabs, so hide it for now.
                // Count display may be reintroduced in a future release.
                if (isFollowUp()) {
                    visibility = View.GONE
                } else {
                    visibility = View.VISIBLE
                    text =
                        if (totPatients > 1) {
                            getString(R.string.patients_found, totPatients)
                        } else {
                            getString(
                                R.string.one_patient_found,
                            )
                        }
                }
                checkListSize(true)
            }
        }

        // Sort Count
        if (fragmentVm.sortCount() > 0) {
            binding.llSortFilter.btnSort.text = getString(R.string.sort_with_count, " (1)")
        } else {
            binding.llSortFilter.btnSort.text = getString(R.string.sort_with_count, "")
        }

        // Filter Count
        val filterCount = fragmentVm.filterCount()
        if (filterCount > 0) {
            binding.llSortFilter.btnFilter.text =
                getString(R.string.filter_with_count, " ($filterCount)")
        } else {
            binding.llSortFilter.btnFilter.text = getString(R.string.filter_with_count, "")
        }
    }

    override fun onSelectedPatient(item: PatientListResModel) {
        when (fragmentVm.origin) {
            UIConstants.ENROLLMENT_UNIQUE_ID -> {
                proceedRegistration(item)
            }

            UIConstants.FOLLOW_UP -> {
                shouldShowPatientHistory = true
                fragmentVm.getTCPatientDetails(
                    ctx = requireContext(),
                    patientTrackId = item.id!!,
                    upazilaId = item.upazilaId,
                )
            }

            else -> {
                if (CommonUtils.isNurse() && !item.isConfirmDiagnosis) {
                    proceedRegistration(item)
                } else {
                    selectedPatientAction(item)
                }
            }
        }
    }

    private fun proceedRegistration(item: PatientListResModel) {
        if (item.patientStatus.equals(DefinedParams.ENROLLED, true)) {
            val programId = if (item.programId == null) "-" else item.programId.toString()
            val errorMsg: String =
                if (programId.isNotEmpty()) {
                    getString(R.string.patient_already_enrolled_with_program_id) + item.programId
                } else {
                    getString(R.string.patient_already_enrolled)
                }
            val builder = AlertDialog.Builder(requireContext())
            builder.setTitle(null)
            builder.setMessage(errorMsg)
            builder.setPositiveButton(getString(R.string.ok)) { dialog, _ ->
                dialog.dismiss()
            }
            builder.show()
        } else {
            confirmDiagnosis(item)
        }
    }

    private fun registerAndConfirmDiagnosis() {
        val intent = Intent(requireContext(), TermsAndConditionActivity::class.java)
        intent.putExtra(IntentConstants.INTENT_ENROLLMENT, true)
        intent.putExtra(IntentConstants.IS_FROM_DIRECT_ENROLLMENT, true)
        startActivity(intent)
    }

    private fun confirmDiagnosis(item: PatientListResModel) {
        startActivity(
            Intent(
                requireContext(),
                EnrollmentFormBuilderActivity::class.java,
            ).apply {
                putExtra(
                    DefinedParams.PATIENT_ID,
                    item.id ?: -1L,
                )
                putExtra(
                    IntentConstants.INTENT_MEMBER_REFERENCE,
                    item.memberReference,
                )
                putExtra(
                    IntentConstants.IS_FROM_DIRECT_ENROLLMENT,
                    true,
                )
                putExtra(
                    DefinedParams.SCREENING_ID,
                    item.id ?: -1L,
                )
                putExtra(
                    DefinedParams.IS_CONFIRM_DIAGNOSIS,
                    true,
                )
            },
        )
    }

    override fun onRegisterPatientCall(item: PatientListResModel) {
        if (hasTelephonyFeature()) {
            item.id?.let {
                shouldShowPatientHistory = false
                activityVm.callUpazilaId = item.upazilaId
                fragmentVm.getTCPatientDetails(
                    ctx = requireContext(),
                    patientTrackId = it,
                    upazilaId = item.upazilaId,
                    callType = CommonUtils.getCallType(fragmentVm.followUpType),
                    encounterId = item.encounterId,
                )
            }
        } else {
            (activity as BaseActivity).showErrorDialogue(
                message = getString(R.string.device_phone_info),
                callback = {
                    (activity as BaseActivity).finish()
                },
            )
        }
    }

    private fun hasTelephonyFeature(): Boolean {
        val packageManager = (activity as BaseActivity).packageManager
        return packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    }

    private fun selectedPatientAction(item: PatientListResModel) {
        item.id?.let { patientRef ->
            item.memberReference?.let { memberRef ->
                item.patientId?.let { patientId ->
                    item.patientReference?.let { patientReference ->
                        fragmentVm.createPatientVisit(
                            requireContext(),
                            patientRef,
                            memberRef,
                            patientId,
                            patientReference,
                            activityVm.patientVisitCreateDaysMagnitude,
                        )
                    }
                }
            }
        }
    }

    private fun startNewReviewActivity(details: PatientDetails) {
        when (fragmentVm.origin) {
            UIConstants.MY_PATIENTS_UNIQUE_ID -> {
                val intent = Intent(
                    requireContext(),
                    NurseMedicalReviewActivity::class.java,
                )
                intent.putExtra(IntentConstants.INTENT_PATIENT_ID, details.patientID)
                intent.putExtra(IntentConstants.INTENT_PATIENT_ID_STRING, details.patientIdString)
                intent.putExtra(IntentConstants.INTENT_VISIT_ID, details.visitID)
                intent.putExtra(IntentConstants.INTENT_ENCOUNTER_REFERENCE, details.encounterReference)
                intent.putExtra(IntentConstants.INTENT_MEMBER_REFERENCE, details.memberReference)
                intent.putExtra(IntentConstants.INTENT_PATIENT_REFERENCE, details.patientReference)
                intent.putExtra(IntentConstants.INTENT_INITIAL_REVIEW, details.initialReview)
                intent.putExtra(IntentConstants.SHOW_CONTINUOUS_MEDICAL_REVIEW, false)
                intent.putExtra(DefinedParams.ORIGIN, fragmentVm.origin)
                refreshPatientList.launch(intent)
            }

            UIConstants.PRESCRIPTION_UNIQUE_ID -> {
                val intent = Intent(requireContext(), PrescriptionRefillActivity::class.java)
                intent.putExtra(IntentConstants.INTENT_PATIENT_ID, details.patientID)
                intent.putExtra(IntentConstants.INTENT_VISIT_ID, details.visitID)
                startActivity(intent)
            }

            UIConstants.DISPENSE -> {
                val intent = Intent(requireContext(), NCDPharmacistActivity::class.java)
                intent.putExtra(NCDMRUtil.EncounterReference, details.encounterReference)
                intent.putExtra(CommonDefinedParams.FhirId, details.patientID.toString())
                intent.putExtra(CommonDefinedParams.PatientId, details.patientIdString)
                intent.putExtra(CommonDefinedParams.ORIGIN, fragmentVm.origin)
                startActivity(intent)
            }
        }
    }

    private fun getPatients() {
        if (isFollowUp()) {
            fragmentVm.fetchUnionOrAccountIdList()
        } else {
            fetchPatientList()
        }
    }

    private fun fetchPatientList() {
        fragmentVm.refreshPatients()
    }

    private fun checkListSize(hasPatients: Boolean) {
        binding.btnEnrol.visibility = handleRegistrationBtnVisibility(false)
        binding.btnScreening.visibility = View.GONE

        binding.tvNoPatientsFound.visibility = if (hasPatients) View.GONE else View.VISIBLE
        binding.rvPatientsList.visibility = if (hasPatients) View.VISIBLE else View.GONE
        if (showSortFilter(hasPatients)) {
            binding.llSortFilter.root.visibility = View.VISIBLE
            binding.llSortFilter.btnSort.visibility = needSort()
            binding.llSortFilter.btnFilter.visibility = View.VISIBLE
        } else if (isFollowUp()) {
            binding.llSortFilter.root.visibility = View.VISIBLE
            binding.llSortFilter.btnSort.visibility = if (isFollowUp()) View.VISIBLE else View.GONE
            binding.llSortFilter.btnFilter.visibility = View.VISIBLE
        } else {
            binding.llSortFilter.root.visibility = View.GONE
        }

        validateCheckList(hasPatients)
    }

    private fun needSort(): Int = if (CommonUtils.isNurse()) View.GONE else View.VISIBLE

    private fun validateCheckList(hasPatients: Boolean) {
        if (hasPatients) {
            // Empty Block
        } else {
            if (fragmentVm.origin == UIConstants.ENROLLMENT_UNIQUE_ID) {
                binding.tvNoPatientsFound.text = getString(R.string.no_patient_found)
                binding.btnEnrol.visibility = handleRegistrationBtnVisibility(true)
                binding.btnScreening.visibility = View.GONE
            } else if (fragmentVm.origin == UIConstants.PSYCHOLOGICAL) {
                binding.tvNoPatientsFound.text = getString(R.string.no_patient_found)
            } else if (isFollowUp()) {
                binding.tvNoPatientsFound.text = getString(R.string.no_patient_found)
            } else if (fragmentVm.origin == UIConstants.MY_PATIENTS_UNIQUE_ID) {
                binding.tvNoPatientsFound.text = getString(R.string.no_patient_found)
                binding.btnEnrol.setText(R.string.register)
                binding.btnEnrol.visibility = handleRegistrationBtnVisibility(true)
            } else {
                binding.tvNoPatientsFound.text = getString(R.string.screening_after_search)
                if (fragmentVm.origin == UIConstants.ASSESSMENT_UNIQUE_ID) {
                    binding.btnScreening.visibility = View.VISIBLE
                    binding.btnEnrol.visibility = handleRegistrationBtnVisibility(false)
                }
            }
        }
    }

    private fun handleRegistrationBtnVisibility(visible: Boolean): Int = if (visible && SecuredPreference.canDoRegistration()) View.VISIBLE else View.GONE

    private fun filterModel(): FilterModel =
        fragmentVm.filter?.copy(origin = fragmentVm.origin, selectedTab = fragmentVm.followUpType) ?: FilterModel(
            origin = fragmentVm.origin,
            selectedTab = fragmentVm.followUpType,
        )

    private fun sortModel(): SortModel =
        fragmentVm.sort?.copy(origin = fragmentVm.origin, followUpType = fragmentVm.followUpType)
            ?: SortModel(origin = fragmentVm.origin, followUpType = fragmentVm.followUpType)

    private val clickListener = View.OnClickListener { v ->
        when (v) {
            binding.llExactSearch.btnSearch -> {
                fragmentVm.setAnalyticsData(
                    eventName = fragmentVm.eventName + " ${AnalyticsDefinedParams.SEARCH_TRIGGERED}",
                )
                hideKeyboard(v)
                performExactSearch()
                networkAvailability()
            }

            binding.llExactSearch.ivQRSearch -> {
                fragmentVm.setAnalyticsData(
                    eventName = "${fragmentVm.eventName} ${AnalyticsDefinedParams.QR_SEARCH_TRIGGERED}",
                )
                try {
                    if (ContextCompat.checkSelfPermission(
                            requireContext(),
                            Manifest.permission.CAMERA,
                        ) == PackageManager.PERMISSION_DENIED
                    ) {
                        ActivityCompat.requestPermissions(
                            activity as BaseActivity,
                            arrayOf(Manifest.permission.CAMERA),
                            QRScanResult.REQUEST_CODE,
                        )
                    } else {
                        startScanning()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            binding.btnEnrol -> {
                registerAndConfirmDiagnosis()
            }

            binding.llSortFilter.btnFilter -> {
                activityVm.filter = filterModel()
                fragmentVm.setAnalyticsData(
                    eventName = fragmentVm.eventName + " ${AnalyticsDefinedParams.FILTER_TRIGGERED}",
                )
                FilterDialogFragment
                    .newInstance()
                    .show(childFragmentManager, FilterDialogFragment.TAG)
            }

            binding.llSortFilter.btnSort -> {
                activityVm.sort = sortModel()
                fragmentVm.setAnalyticsData(
                    eventName = fragmentVm.eventName + " ${AnalyticsDefinedParams.SORT_TRIGGERED}",
                )
                SortingDialogFragment
                    .newInstance()
                    .show(childFragmentManager, SortingDialogFragment.TAG)
            }
        }
    }

    private fun performExactSearch() {
        fragmentVm.searchPatientId = binding.llExactSearch.etPatientSearch.text
            .toString()
            .trim()
    }

    private fun networkAvailability() {
        if (connectivityManager.isNetworkAvailable()) {
            binding.rvPatientsList.addOnLayoutChangeListener(patientListLayoutListener)
            clearQrSearch()
            // Search (or clear-search) only changes this tab's list, so sibling caches stand
            // (no invalidateAllTabs). Drop this tab's cache and stamp the current shared
            // listCacheVersion: after load, hasLoadedList becomes true and resume can reuse
            // this list while versions still match. If we skipped the stamp after a shared
            // bump (loadedListVersion != listCacheVersion), every later resume would refetch.
            if (isFollowUp()) {
                fragmentVm.hasLoadedList = false
                fragmentVm.loadedListVersion = activityVm.listCacheVersion
            }
            getPatients()
        } else {
            (activity as BaseActivity).showErrorDialogue(
                getString(R.string.error),
                getString(R.string.no_internet_error),
                isNegativeButtonNeed = false,
            ) {}
        }
    }

    private fun clearQrSearch() {
        fragmentVm.apply {
            if (isQRSearch) {
                isQRSearch = false
                searchQRValue = null
            }
        }
    }

    /**
     * Whether the patient list API should run.
     * For Nurse My Patients (search-first), [searchPatientId] keeps filter/sort/refresh
     * working after a text search; QR uses [PatientListViewModel.isQRSearch].
     */
    private fun displayPatients(): Boolean =
        fragmentVm.isPatientListRequired() ||
            fragmentVm.isQRSearch ||
            fragmentVm.searchPatientId.isNotBlank()

    private fun isFollowUp(): Boolean = fragmentVm.origin == UIConstants.FOLLOW_UP

    private fun callPatientsAPI() {
        dialerOpened = false // Reset only when a new API call is made
        // Mark this tab's list as loading under the current shared generation. Stamp
        // loadedListVersion = listCacheVersion so that: (1) if versions were already equal,
        // resume can reuse this list after patientsCount sets hasLoadedList; (2) if this tab
        // was stale (loadedListVersion != listCacheVersion after filter / call-result / etc.),
        // catching up here prevents endless refetch on every later resume.
        if (isFollowUp()) {
            fragmentVm.hasLoadedList = false
            fragmentVm.loadedListVersion = activityVm.listCacheVersion
        }
        binding.tvPatientCount.visibility = View.GONE
        patientsListAdapter.submitData(lifecycle, PagingData.empty())
        if (displayPatients()) {
            if (isFollowUp()) {
                getPatientCallRegister()
            } else {
                getPatients()
            }
        }
    }

    private fun getPatientCallRegister() {
        fragmentVm.getPatientCallRegister(requireContext(), activityVm.callUpazilaId)
    }

    /**
     * Nurse My Patients filter visibility (text search only; QR is separate and does not use filters):
     * - Hidden with no search text, or when search itself returns no patients (e.g. "yyy").
     * - Shown when the list has patients.
     * - Kept shown when the list is empty but a filter is applied, so the user can clear/change it.
     */
    private fun showSortFilter(hasPatients: Boolean): Boolean {
        if (fragmentVm.origin == UIConstants.MY_PATIENTS_UNIQUE_ID && CommonUtils.isNurse()) {
            if (fragmentVm.searchPatientId.isBlank()) return false
            return hasPatients || fragmentVm.filterCount() > 0
        }
        return false
    }

    private val qrScanLauncher: ActivityResultLauncher<Intent> =
        registerForActivityResult(QRScanContract()) { result ->
            if (result.resultString != null) {
                if (result.resultString.isNotBlank()) {
                    binding.llExactSearch.etPatientSearch.text
                        ?.clear()
                    fragmentVm.apply {
                        isQRSearch = true
                        searchQRValue = result.resultString

                        searchPatientId = ""

                        filter = null
                        sort = null

                        callPatientsAPI()
                    }
                } else {
                    (activity as BaseActivity).showErrorDialogue(
                        getString(R.string.invalid_qr),
                        getString(R.string.scan_valid_qr),
                        isNegativeButtonNeed = false,
                    ) {}
                }
            }
        }

    private fun startScanning() {
        qrScanLauncher.launch(
            Intent(requireContext(), QRScannerActivity::class.java).apply {
                putExtra(QRScanResult.REQUEST_FROM, fragmentVm.origin)
            },
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == QRScanResult.REQUEST_CODE) {
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startScanning()
            } else {
                // Camera permission Denied
            }
        }
    }

    private val patientListLayoutListener = object : View.OnLayoutChangeListener {
        override fun onLayoutChange(
            v: View?,
            left: Int,
            top: Int,
            right: Int,
            bottom: Int,
            oldLeft: Int,
            oldTop: Int,
            oldRight: Int,
            oldBottom: Int,
        ) {
            if (bottom != oldBottom) {
                (binding.rvPatientsList.layoutManager as? GridLayoutManager)?.scrollToPositionWithOffset(
                    0,
                    0,
                )
                binding.rvPatientsList.removeOnLayoutChangeListener(this)
            }
        }
    }

    override fun callRegisterStatus(isSuccess: Boolean) {
        if (isSuccess) {
            // Call Results submit can move/drop the patient on other tabs too.
            // callPatientsAPI() refreshes only this tab; bump version so siblings refetch on open.
            if (isFollowUp()) activityVm.invalidateAllTabs()
            callPatientsAPI()
        }
    }

    private val refreshPatientList =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == Activity.RESULT_OK) {
                callPatientsAPI()
            }
        }

    private var patientListLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                getPatients()
            }
        }

    override fun filter(filterModel: FilterModel) {
        fragmentVm.filter = filterModel
        activityVm.filter = filterModel
        binding.rvPatientsList.addOnLayoutChangeListener(patientListLayoutListener)
        clearQrSearch()
        // Filter is shared across tabs. callPatientsAPI() reloads only this tab; without a version
        // bump, siblings still look cache-valid (hasLoadedList + old loadedListVersion) and would
        // keep showing their pre-filter list when opened. invalidateAllTabs() on activityVm marks
        // them stale.
        if (isFollowUp()) activityVm.invalidateAllTabs()
        callPatientsAPI()
    }

    override fun sort(sortModel: SortModel?) {
        fragmentVm.sort = sortModel
        binding.rvPatientsList.addOnLayoutChangeListener(patientListLayoutListener)
        clearQrSearch()
        // Sort is per-tab only, so no invalidateAllTabs(): callPatientsAPI() drops this tab's
        // cache and sibling tabs keep their own lists.
        callPatientsAPI()
    }

    private var upazilaPopup: PopupWindow? = null

    private fun isUpazilaSelectorEnabled(): Boolean = CommonUtils.isNurse() && fragmentVm.origin == UIConstants.MY_PATIENTS_UNIQUE_ID

    /**
     * Shows the Nurse My Patients "Searching in" selector, loads the district's upazilas and,
     * when no upazila is in the filter yet, scopes the search to the Nurse's own upazila.
     */
    private fun initUpazilaSelector() {
        if (!isUpazilaSelectorEnabled()) return
        binding.llUpazilaSelector.safeClickListener { showUpazilaPopup(it) }
        val ownUpazilaId = activityVm.ownUpazilaId()
        if (activityVm.filter?.upazilaIds.isNullOrEmpty() && ownUpazilaId > 0) {
            val scopedFilter = activityVm.filterForUpazila(ownUpazilaId)
            activityVm.filter = scopedFilter
            fragmentVm.filter = scopedFilter
        }
        activityVm.loadDistrictUpazilas()
    }

    private fun updateUpazilaSelector() {
        val upazilas = activityVm.districtUpazilasLiveData.value.orEmpty()
        val isShown = upazilas.isNotEmpty()
        binding.tvSearchingInLabel.isVisible = isShown
        binding.llUpazilaSelector.isVisible = isShown
        if (!isShown) return

        val selectedId = activityVm.selectedUpazilaId()
        binding.tvSelectedUpazila.text = (upazilas.firstOrNull { it.id == selectedId } ?: upazilas.first()).name
        binding.tvMyUpazilaTag.isVisible = selectedId == activityVm.ownUpazilaId()
    }

    /**
     * Opens the upazila list under the selector: own upazila (tagged) first, then the others.
     */
    private fun showUpazilaPopup(anchor: View) {
        val upazilas = activityVm.districtUpazilasLiveData.value.orEmpty()
        if (upazilas.isEmpty() || upazilaPopup?.isShowing == true) return
        val popupBinding = PopupUpazilaListBinding.inflate(layoutInflater)
        val selectedId = activityVm.selectedUpazilaId()
        upazilas.forEachIndexed { index, upazila ->
            if (index == 1) {
                ItemUpazilaHeaderBinding.inflate(layoutInflater, popupBinding.llUpazilaOptions, true)
            }
            val row = ItemUpazilaOptionBinding.inflate(layoutInflater, popupBinding.llUpazilaOptions, true)
            val isSelected = upazila.id == selectedId
            row.tvUpazilaName.text = upazila.name
            row.tvUpazilaTag.isVisible = index == 0
            row.ivUpazilaTick.isVisible = isSelected
            row.root.isSelected = isSelected
            row.root.safeClickListener {
                upazilaPopup?.dismiss()
                onUpazilaPicked(upazila)
            }
        }
        popupBinding.root.measure(
            View.MeasureSpec.makeMeasureSpec(anchor.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val height = minOf(popupBinding.root.measuredHeight, resources.displayMetrics.heightPixels / 2)
        upazilaPopup = PopupWindow(popupBinding.root, anchor.width, height, true).apply {
            elevation = resources.getDimension(R.dimen._8sdp)
            setOnDismissListener { upazilaPopup = null }
            showAsDropDown(anchor, 0, resources.getDimensionPixelSize(R.dimen._4sdp))
        }
    }

    /**
     * Scopes the search to [upazila] in both ViewModels' filter (the filter dialog reads the
     * activity one, the search the fragment one) and returns the screen to its pre-search state.
     */
    private fun onUpazilaPicked(upazila: ChiefDomEntity) {
        if (upazila.id == activityVm.selectedUpazilaId()) return
        val scopedFilter = activityVm.filterForUpazila(upazila.id)
        activityVm.filter = scopedFilter
        fragmentVm.filter = scopedFilter
        updateUpazilaSelector()
        resetToPreSearchState()
    }

    private fun resetToPreSearchState() {
        // Clear searchPatientId first so the search TextWatcher does not post a "0 found" result.
        fragmentVm.searchPatientId = ""
        binding.llExactSearch.etPatientSearch.text
            ?.clear()
        clearQrSearch()
        patientsListAdapter.submitData(lifecycle, PagingData.empty())
        binding.apply {
            tvPatientCount.visibility = View.GONE
            tvNoPatientsFound.visibility = View.GONE
            btnEnrol.visibility = View.GONE
            btnScreening.visibility = View.GONE
            rvPatientsList.visibility = View.GONE
            llSortFilter.root.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        upazilaPopup?.dismiss()
        upazilaPopup = null
        super.onDestroyView()
    }

    override fun getUserJourney(): String = fragmentVm.eventName
}
