package org.medtroniclabs.uhis.ui.patient.fragment

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.AdapterView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.setDialogPercent
import org.medtroniclabs.uhis.appextensions.showToast
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.data.model.UpdatePatientCallRegister
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCallStatus
import org.medtroniclabs.uhis.data.servicerecipient.PatientHistoryData
import org.medtroniclabs.uhis.databinding.CallResultsDialogBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapter
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseDialogFragment
import org.medtroniclabs.uhis.ui.SignedNumberDialog
import org.medtroniclabs.uhis.ui.followup.fragment.PatientDetailHistoryDialogFragment
import org.medtroniclabs.uhis.ui.patient.CallRegisterInterface
import org.medtroniclabs.uhis.ui.patient.viewmodel.PatientListViewModel

@AndroidEntryPoint
class CallResultsDialogFragment : BaseDialogFragment<CallResultsDialogBinding>(), View.OnClickListener {
    private val callViewModel: PatientListViewModel by viewModels()

    /**
     * The host Tele Support screen's view model, which holds the upazila the call-register
     * requests send.
     */
    private val activityVm: PatientListViewModel by activityViewModels()
    private var callRegisterInterface: CallRegisterInterface? = null
    private var ccSpinnerAdapter: CustomSpinnerAdapter? = null
    private var spUnsuccessfulReasonAdapter: CustomSpinnerAdapter? = null
    private var callStartTime: Long? = null
    private var callEndTime: Long? = null
    private var patientHistoryDetail: String? = null

    companion object {
        const val TAG = "CallResultsDialogFragment"
        const val ARG_SELECTED_TAB = "selected_tab"
        const val ARG_PATIENT_TRACK_ID = "patient_track_id"
        const val ARG_ENCOUNTER_ID = "encounter_id"

        fun newInstance(): CallResultsDialogFragment {
            val fragment = CallResultsDialogFragment()
            return fragment
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        val parent = parentFragment
        callRegisterInterface = if (parent is CallRegisterInterface) {
            parent
        } else if (context is CallRegisterInterface) {
            context
        } else {
            throw RuntimeException()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
        arguments?.let { bundle ->
            callViewModel.apply {
                name = bundle.getString(DefinedParams.NAME)
                age = bundle.getLong(DefinedParams.AGE)
                gender = bundle.getString(DefinedParams.GENDER)
                mobile = bundle.getString(DefinedParams.PHONE_NUMBER)
                callId = bundle.getLong(DefinedParams.id)
                callType = bundle.getString(DefinedParams.CALL_TYPE)
                followUpType = bundle.getString(ARG_SELECTED_TAB).orEmpty()
                callPatientTrackId = bundle.getLong(ARG_PATIENT_TRACK_ID).takeIf { bundle.containsKey(ARG_PATIENT_TRACK_ID) }
                callEncounterId = bundle.getString(ARG_ENCOUNTER_ID)
            }
            if (bundle.containsKey(DefinedParams.CALL_START_TIME)) {
                callStartTime = bundle.getLong(DefinedParams.CALL_START_TIME)
            }

            if (bundle.containsKey(DefinedParams.PATIENT_HISTORY)) {
                patientHistoryDetail = bundle.getString(DefinedParams.PATIENT_HISTORY)
            }
        }
        callViewModel.callDateDaysMagnitude = 0
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): CallResultsDialogBinding {
        binding = CallResultsDialogBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(R.color.transparent)
        return binding
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        setObserver()
        prefillData()
        setListeners()
        setupSpinner()
        setupUnsuccessfulSpinner()
        updateButtonStates()
        updateSubmitButtonState()
        binding.etOtherNotes.doOnTextChanged { _, _, _, _ ->
            updateSubmitButtonState()
        }

        if (patientHistoryDetail != null) {
            binding.btnViewPatientDetail.visible()
        } else {
            binding.btnViewPatientDetail.gone()
        }
    }

    private fun setObserver() {
        callViewModel.statusUpdateResponse.observe(viewLifecycleOwner) {
            when (it.state) {
                ResourceState.SUCCESS -> {
                    binding.llLoading.gone()
                    callRegisterInterface?.callRegisterStatus(true)
                    dismiss()
                }

                ResourceState.LOADING -> {
                    binding.llLoading.visible()
                }

                ResourceState.ERROR -> {
                    binding.llLoading.gone()
                }
            }
        }
    }

    private fun prefillData() {
        binding.labelHeader.titleView.text = getString(R.string.call_result)
        binding.tvMobileNumberValue.text = callViewModel.mobile ?: getString(R.string.hyphen_symbol)
        val name = callViewModel.name
        binding.tvNameValue.text =
            if (name != null) CommonUtils.capitalize(name) else getString(R.string.hyphen_symbol)
        binding.tvFollowUpValue.text = getCallType(callViewModel.callType)
    }

    private fun getCallType(callType: String?): String =
        when (callType) {
            DefinedParams.SCREENED -> getString(R.string.screening)
            DefinedParams.OVERDUE -> getString(R.string.overdue)
            DefinedParams.MISSEDVISIT -> getString(R.string.missed_visit)
            DefinedParams.REDRISK -> getString(R.string.red_risk)
            DefinedParams.LTF -> getString(R.string.ltf)
            else -> getString(R.string.hyphen_symbol)
        }

    private fun setupSpinner() {
        val reasonStrings = resources.getStringArray(R.array.call_failure_reason_for_sk)
        val reasonsList = ArrayList<Map<String, Any>>()

        reasonStrings.forEachIndexed { index, reason ->
            reasonsList.add(mapOf(DefinedParams.id to index, DefinedParams.NAME to reason))
        }

        ccSpinnerAdapter = CustomSpinnerAdapter(requireContext())
        ccSpinnerAdapter?.setData(reasonsList)
        binding.spReason.adapter = ccSpinnerAdapter
        binding.spReason.tag = null
        binding.spReason.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>,
                view: View?,
                position: Int,
                id: Long,
            ) {
                val reasonsArray = getSuccessfulCallReasons()

                val selectedReason = if (position > 0 && position < reasonsArray.size) {
                    reasonsArray[position]
                } else {
                    null // "--Select--" selected or invalid index
                }

                if (selectedReason.equals(DefinedParams.COMPLIANCE_TYPE_OTHER)) {
                    binding.tvOtherReason.visibility = View.VISIBLE
                    binding.etOtherNotes.visibility = View.VISIBLE
                    binding.dialogScrollView.post {
                        binding.dialogScrollView.fullScroll(View.FOCUS_DOWN)
                    }
                } else {
                    binding.tvOtherReason.visibility = View.GONE
                    binding.etOtherNotes.visibility = View.GONE
                }
                updateSubmitButtonState()
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun setupUnsuccessfulSpinner() {
        val reasonStrings = resources.getStringArray(R.array.call_unsuccessful_reasons)
        val reasonsList = ArrayList<Map<String, Any>>()

        reasonStrings.forEachIndexed { index, reason ->
            reasonsList.add(mapOf(DefinedParams.id to index, DefinedParams.NAME to reason))
        }

        spUnsuccessfulReasonAdapter = CustomSpinnerAdapter(requireContext())
        spUnsuccessfulReasonAdapter?.setData(reasonsList)
        binding.spUnsuccessfulReason.adapter = spUnsuccessfulReasonAdapter
        binding.spUnsuccessfulReason.tag = null
        binding.spUnsuccessfulReason.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>,
                    view: View?,
                    position: Int,
                    id: Long,
                ) {
                    updateSubmitButtonState()
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }
    }

    private fun setListeners() {
        binding.btnViewPatientDetail.safeClickListener {
            patientHistoryDetail?.let {
                val type = object : TypeToken<ArrayList<PatientHistoryData>>() {}.type
                val historyList: List<PatientHistoryData> = Gson().fromJson(it, type)
                val dialog = PatientDetailHistoryDialogFragment.newInstance(historyList)
                dialog.show(childFragmentManager, PatientDetailHistoryDialogFragment::class.simpleName)
            }
        }

        binding.labelHeader.ivClose.visibility = View.INVISIBLE
        binding.tvSuccessful.safeClickListener(this)
        binding.tvUnsuccessful.safeClickListener(this)
        binding.tvUnsuccessful.background =
            ContextCompat.getDrawable(requireContext(), R.drawable.right_mh_view_selector)
        binding.tvYes.safeClickListener(this)
        binding.tvNo.safeClickListener(this)
        binding.btnSubmit.safeClickListener {
            val totalTimeTaken = calculateTotalTimeTaken()

            if (callViewModel.isCalled == true) {
                updateValueForSuccessful()
            } else {
                callViewModel.callResultStatus = FollowUpCallStatus.UNSUCCESSFUL.name
                callViewModel.otherReason = null
                val reasonsArray = arrayOf(
                    getString(R.string.please_select),
                    DefinedParams.WRONG_NUMBER,
                    DefinedParams.UNREACHABLE,
                )
                val selectedReasonPosition = binding.spUnsuccessfulReason.selectedItemPosition

                callViewModel.reason = if (selectedReasonPosition != 0) {
                    reasonsArray[selectedReasonPosition]
                } else {
                    null
                }
            }
            updateStatus(
                callViewModel.callResultStatus,
                callViewModel.isWillingToVisit,
                callViewModel.reason,
                callViewModel.otherReason,
                totalTimeTaken = totalTimeTaken,
            )
        }
        updateButtonStates()
        if (callViewModel.isNonProdEnv()) {
            binding.labelHeader.titleView.setOnLongClickListener {
                SignedNumberDialog.show(requireContext(), callViewModel.callDateDaysMagnitude) {
                    callViewModel.callDateDaysMagnitude = it
                    requireContext().showToast("Call date days magnitude : ${callViewModel.callDateDaysMagnitude}")
                }
                true
            }
        }
    }

    private fun updateValueForSuccessful() {
        callViewModel.callResultStatus = FollowUpCallStatus.SUCCESSFUL.name
        if (callViewModel.isWillingToVisit == false) {
            val reasonsArray = getSuccessfulCallReasons()
            val selectedReasonPosition = binding.spReason.selectedItemPosition

            val selectedReason = if (selectedReasonPosition != 0) {
                reasonsArray[selectedReasonPosition]
            } else {
                null // "--Select--" selected
            }

            callViewModel.reason = selectedReason
            callViewModel.otherReason = if (binding.etOtherNotes.isVisible) {
                binding.etOtherNotes.text
                    ?.toString()
                    ?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        } else {
            callViewModel.reason = null
            callViewModel.otherReason = null
        }
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.tvSuccessful -> {
                callViewModel.isCalled = true
                callViewModel.isWillingToVisit = null
                callStartTime?.let {
                    callEndTime = System.currentTimeMillis()
                }
                // Reset spinner to '--select--'
                binding.spReason.setSelection(0)
                // Clear other reason EditText
                binding.etOtherNotes.setText("")
                updateButtonStates()
                binding.dialogScrollView.post {
                    binding.dialogScrollView.smoothScrollTo(0, binding.tvYes.top)
                }
            }

            R.id.tvUnsuccessful -> {
                callViewModel.isCalled = false
                callViewModel.isWillingToVisit = null
                // Reset spinner to '--select--'
                binding.spReason.setSelection(0)
                // Clear other reason EditText
                binding.etOtherNotes.setText("")
                updateButtonStates()
                binding.dialogScrollView.post {
                    binding.dialogScrollView.smoothScrollTo(0, binding.spUnsuccessfulReason.top)
                }
            }

            R.id.tvYes -> {
                callViewModel.isWillingToVisit = true
                // Reset spinner to '--select--'
                binding.spReason.setSelection(0)
                // Clear other reason EditText
                binding.etOtherNotes.setText("")
                updateButtonStates()
            }

            R.id.tvNo -> {
                callViewModel.isWillingToVisit = false
                updateButtonStates()
                binding.dialogScrollView.post {
                    binding.dialogScrollView.smoothScrollTo(0, binding.spReason.top)
                }
            }
        }
    }

    private fun updateButtonStates() {
        binding.tvYes.isSelected = callViewModel.isWillingToVisit == true
        binding.tvNo.isSelected = callViewModel.isWillingToVisit == false
        binding.tvSuccessful.isSelected = callViewModel.isCalled == true
        binding.tvUnsuccessful.isSelected = callViewModel.isCalled == false

        when (callViewModel.isCalled) {
            true -> {
                binding.tvUHC.visibility = View.VISIBLE
                binding.visitBtn.visibility = View.VISIBLE
                binding.spUnsuccessfulReason.visibility = View.GONE
                binding.tvReasonUnsuccess.visibility = View.GONE
                binding.spUnsuccessfulReason.setSelection(0)
            }

            false -> {
                binding.tvUHC.visibility = View.GONE
                binding.visitBtn.visibility = View.GONE
                binding.tvReasonUnsuccess.visibility = View.VISIBLE
                binding.spUnsuccessfulReason.visibility = View.VISIBLE
            }

            else -> {
                binding.tvUHC.visibility = View.GONE
                binding.visitBtn.visibility = View.GONE
                binding.spUnsuccessfulReason.visibility = View.GONE
                binding.tvReasonUnsuccess.visibility = View.GONE
            }
        }

        if (callViewModel.isWillingToVisit == false && callViewModel.callType != DefinedParams.SCREENED) {
            binding.reasonGroup.visibility = View.VISIBLE
        } else {
            binding.reasonGroup.visibility = View.GONE
            binding.tvOtherReason.visibility = View.GONE
            binding.etOtherNotes.visibility = View.GONE
        }
        updateSubmitButtonState()
    }

    private fun updateSubmitButtonState() {
        val isSuccessful = callViewModel.isCalled == true
        val isYes = callViewModel.isWillingToVisit == true
        val isNo = callViewModel.isWillingToVisit == false
        val reasonsArray = getSuccessfulCallReasons()
        val selectedReasonPosition = binding.spReason.selectedItemPosition

        val selectedReason =
            if (selectedReasonPosition > 0 && selectedReasonPosition < reasonsArray.size) {
                reasonsArray[selectedReasonPosition]
            } else {
                null // "--Select--" selected or invalid index
            }
        val selectedUnsuccessfulReason = binding.spUnsuccessfulReason.selectedItem?.toString()
            ?: getString(R.string.please_select)

        val canSubmit =
            (isSuccessful && isYes) ||
                (isSuccessful && isNo && canAllowForNo(selectedReason)) ||
                (
                    callViewModel.isCalled == false &&
                        selectedUnsuccessfulReason != getString(
                            R.string.please_select,
                        )
                )

        val canEnable = if (selectedReason.equals(DefinedParams.COMPLIANCE_TYPE_OTHER) &&
            binding.etOtherNotes.isVisible &&
            binding.etOtherNotes.text?.isEmpty() == true
        ) {
            false
        } else {
            canSubmit
        }

        binding.btnSubmit.isEnabled = canEnable
    }

    private fun canAllowForNo(selectedReason: String?): Boolean =
        if (binding.spReason.isVisible) {
            selectedReason != null && selectedReason != getString(R.string.please_select)
        } else {
            true
        }

    private fun calculateTotalTimeTaken(): Double? =
        callStartTime?.let { startTime ->
            val endTime = callEndTime ?: System.currentTimeMillis()
            val durationInMillis = endTime - startTime
            durationInMillis / 60000.0
        }

    private fun updateStatus(
        status: String,
        willingToVisit: Boolean?,
        reason: String?,
        otherReason: String?,
        totalTimeTaken: Double? = null,
    ) {
        callViewModel.callId?.let {
            callViewModel.updateCallStatus(
                UpdatePatientCallRegister(
                    it,
                    status = status,
                    callType = CommonUtils.getCallType(callViewModel.callType) ?: DefinedParams.SCREENED,
                    isWillingToVisitUHC = willingToVisit,
                    reason = reason,
                    otherReason = otherReason,
                    wrongNumber = reason?.equals(
                        DefinedParams.WRONG_NUMBER,
                        ignoreCase = true,
                    ) == true,
                    duration = totalTimeTaken,
                    upazilaId = activityVm.callUpazilaId,
                ),
            )
        }
    }

    override fun onStart() {
        super.onStart()
        if (CommonUtils.checkIsLargeTablet(requireContext())) {
            setDialogPercent(75, getHeightPercentage())
        } else if (CommonUtils.checkIsTablet(requireContext())) {
            setDialogPercent(75, getHeightPercentage())
        } else {
            setDialogPercent(95, getHeightPercentage())
        }
    }

    private fun getHeightPercentage(): Int {
        val orientation = resources.configuration.orientation
        return if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            85
        } else {
            70
        }
    }

    private fun getSuccessfulCallReasons(): Array<String> =
        arrayOf(
            getString(R.string.please_select),
            DefinedParams.TREATMENT_FROM_OTHER_FACILITY,
            DefinedParams.NO_MEDICINE,
            DefinedParams.LONG_DISTANCE,
            DefinedParams.TRANSPORTATION_AND_UNSUPPLIED_MEDICINE_COST,
            DefinedParams.LONG_WAITING_QUEUE,
            DefinedParams.MIGRATED_TO_OTHER_PLACE,
            DefinedParams.DIED,
            DefinedParams.COMPLIANCE_TYPE_OTHER,
        )

    override fun getUserJourney(): String = AnalyticsDefinedParams.CALL_RESULT_DIALOG
}
