package com.medtroniclabs.spice.ui.medicalreview.fragment

import android.os.Bundle
import android.os.SystemClock
import android.text.SpannableStringBuilder
import android.text.method.LinkMovementMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.AdapterView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.medtroniclabs.spice.BuildConfig
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.CustomSpinnerAdapter
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.MedicalReviewConstant
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.databinding.FragmentAssessmentHistoryBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils.getGlucoseUnit
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseFragment
import com.medtroniclabs.spice.ui.MySpannable
import com.medtroniclabs.spice.ui.medicalreview.dialog.BloodGlucoseReadingDialog
import com.medtroniclabs.spice.ui.medicalreview.dialog.BloodPressureVitalsDialog
import com.medtroniclabs.spice.ui.medicalreview.dialog.SymptomsDialog
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel

class AssessmentHistoryFragment : BaseFragment(), View.OnClickListener {

    private var isBPSummary: Boolean = false
    private lateinit var binding: FragmentAssessmentHistoryBinding
    private val viewModel: PatientDetailViewModel by activityViewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            it.getString(TAG)?.let { tag ->
                isBPSummary = (tag == BP_TAG)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAssessmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeViews()
        attachObservers()
    }

    private fun attachObservers() {
        viewModel.selectedBGDropDown.observe(viewLifecycleOwner) { num ->
            if (!isBPSummary) {
                viewModel.patientBloodGlucoseListResponse.value?.data?.let { response ->
                    response.glucoseLogList?.let { logList ->
                        populateBGDetails(logList, num, response)
                    }
                }
            }
        }

        viewModel.refreshGraphDetails.observe(viewLifecycleOwner) { resourceState ->
            getResourcesValue(resourceState)

        }
        viewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            getResourcesValue(resourceState)
        }
        viewModel.patientBPLogGraphListResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showGraphLoader()
                }
                ResourceState.ERROR -> {
                    hideGraphLoader()
                }
                ResourceState.SUCCESS -> {
                    hideGraphLoader()
                    if (isBPSummary)
                        loadBPValues(resourceState.data)
                }
            }
        }

        viewModel.patientBloodGlucoseListResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showGraphLoader()
                }
                ResourceState.ERROR -> {
                    hideGraphLoader()
                }
                ResourceState.SUCCESS -> {
                    hideGraphLoader()
                    if (!isBPSummary)
                        loadBGValues(resourceState.data)
                }
            }
        }
    }

    private fun getResourcesValue(resourceState: Resource<Any>) {
        when (resourceState.state) {
            ResourceState.SUCCESS -> {
                getValues(refreshDetails = true)
            }
            else -> {
                //Invoked if response state is not success
            }
        }
    }

    private fun populateBGDetails(
        logList: ArrayList<BloodGlucose>,
        num: Int?,
        response: BloodGlucoseListResponse
    ) {
        var type: String? = null
        if (num == 1) type = DefinedParams.fbs else if (num == 2) type =
            DefinedParams.rbs
        if (type != null) {
            val haveData = logList.firstOrNull { it.glucoseType == type }
            if (haveData != null)
                renderLatestBGLogDetails(response.latestGlucoseLog)
            else
                renderLatestBGLogDetails(null)
        } else
            renderLatestBGLogDetails(response.latestGlucoseLog)
    }

    private fun hideGraphLoader() {
        binding.clGraph.visibility = View.VISIBLE
        binding.btnAddNewReading.visibility = View.VISIBLE
        binding.CenterProgress.visibility = View.GONE

        assessmentBpBg()
    }

    private fun assessmentBpBg() {
        if (CommonUtils.isNurse()) {
            binding.btnAddNewReading.text =
                if (isBPSummary) getString(R.string.add_blood_pressure_readings) else getString(
                    R.string.add_blood_glucose_readings
                )
            binding.btnAddNewReading.visibility = View.VISIBLE
        } else
            binding.btnAddNewReading.visibility = View.GONE
    }

    private fun showGraphLoader() {
        binding.clGraph.visibility = View.GONE
        binding.btnAddNewReading.visibility = View.GONE
        binding.CenterProgress.visibility = View.VISIBLE
    }

    private fun loadBPValues(bpLog: BPLogListResponse?) {
        bpLog?.let {
            it.total?.let {
                viewModel.totalBPTotalCount = it//7
            }
            if (binding.llSummaryDetails.ivGraphNext.tag == isBPSummary && binding.llSummaryDetails.ivGraphPrevious.tag == isBPSummary) {
                binding.llSummaryDetails.ivGraphNext.isEnabled = bpLog.skip != 0
                binding.llSummaryDetails.ivGraphPrevious.isEnabled = viewModel.totalBPTotalCount != null && viewModel.totalBPCount < (viewModel.totalBPTotalCount!! / DefinedParams.GraphPageLimit)
            }
            it.latestBpLog?.let {
                viewModel.latestBpLogResponse = it
            }
            renderLatestBPLogDetails(viewModel.latestBpLogResponse)
            renderBPLogsToGraph(it)
        }
    }

    private fun renderLatestBPLogDetails(latestBPLog: BPResponse?) {
        latestBPLog?.apply {
            if (CommonUtils.isUS()){
                binding.llSummaryDetails.tvValue.text = DateUtils.convertDateTimeToDate(
                    bpTakenOn,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_MMMddyyyy
                ).ifEmpty { getString(R.string.separator_hyphen) }
            }else{
                binding.llSummaryDetails.tvValue.text = DateUtils.convertDateTimeToDate(
                    bpTakenOn,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                ).ifEmpty { getString(R.string.separator_hyphen) }
            }
            binding.llSummaryDetails.tvValue.text = getString(
                R.string.average_mmhg_string,
                CommonUtils.getDecimalFormatted(avgSystolic),
                CommonUtils.getDecimalFormatted(avgDiastolic)
            )
            setSymptoms(symptoms?.joinToString(separator = ", ") ?: "")
        }
    }

    private fun setSymptoms(symptoms: String) {
        val expandText = getString(R.string.see_more)

        val tv = binding.llSummaryDetails.tvSymptomValue
        tv.text = symptoms.ifEmpty { "-" }

        val vto = tv.viewTreeObserver
        vto.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                val obs = tv.viewTreeObserver
                obs.removeOnGlobalLayoutListener(this)
                if (tv.lineCount >= 2) {
                    val firstLineLength = tv.layout.getLineEnd(0)
                    val secondLineLength = tv.layout.getLineEnd(1) - firstLineLength
                    val minCharsToShow = 5
                    if (secondLineLength > 1) {
                        val shrinkLength =
                            if (secondLineLength >= minCharsToShow) minCharsToShow else secondLineLength - 1
                        val actualText = tv.text.subSequence(0, firstLineLength + shrinkLength)
                            .toString() + expandText
                        tv.movementMethod = LinkMovementMethod.getInstance()
                        tv.setText(
                            getSpannableString(
                                symptoms,
                                actualText,
                                expandText
                            ), TextView.BufferType.SPANNABLE
                        )
                    }
                }
            }
        })
    }

    private fun getSpannableString(
        symptoms: String,
        str: String,
        spannableText: String
    ): SpannableStringBuilder {
        val ssb = SpannableStringBuilder(str)
        if (str.contains(spannableText)) {
            ssb.setSpan(object : MySpannable(requireContext(), false) {
                private var lastTimeClicked: Long = 0
                override fun onClick(p0: View) {
                    if (SystemClock.elapsedRealtime() - lastTimeClicked < 1000) {
                        return
                    }
                    lastTimeClicked = SystemClock.elapsedRealtime()
                    SymptomsDialog.newInstance(symptoms)
                        .show(childFragmentManager, SymptomsDialog.TAG)
                }
            }, str.indexOf(spannableText), str.indexOf(spannableText) + spannableText.length, 0)
        }
        return ssb
    }

    private fun renderBPLogsToGraph(log: BPLogListResponse) {
        log.bpLogList?.let { bpLogs ->
            if (bpLogs.isNotEmpty()) {
                hideNoRecordView()
                val bundle = Bundle().apply {
                    putString(TAG, BP_TAG)
                    putSerializable(IntentConstants.graphDetails, log)
                }
                var dataSetOneTitle = ""
                var dataSetTwoTitle = ""
                log.bpThreshold?.let {
                    dataSetOneTitle = "Sys: ${it.systolic} (Optimal)"
                    dataSetTwoTitle = "Dia: ${it.diastolic} (Optimal)"
                }
                binding.tvLineOne.text = getString(R.string.systolic)
                binding.tvLineTwo.text = getString(R.string.diastolic)
                replaceFragmentInId<AssessmentHistoryGraph>(bundle = bundle)
            } else {
                showNoRecordView()
            }
        } ?: kotlin.run {
            showNoRecordView()
        }
    }

    private fun loadBGValues(data: BloodGlucoseListResponse?) {
        data?.let { it ->
            if (binding.llSummaryDetails.ivGraphNext.tag == isBPSummary && binding.llSummaryDetails.ivGraphPrevious.tag == isBPSummary) {
                binding.llSummaryDetails.ivGraphNext.isEnabled = it.skip != 0
                binding.llSummaryDetails.ivGraphPrevious.isEnabled =
                    viewModel.totalBGCount < (it.total / DefinedParams.GraphPageLimit)
            }
            renderLatestBGLogDetails(data.latestGlucoseLog)
            renderBGLogsToGraph(it)
        }
    }

    private fun renderLatestBGLogDetails(latestGlucoseLog: BloodGlucose?) {
        latestGlucoseLog?.apply {
            if (glucoseDateTime != null) {
                if (CommonUtils.isUS()){
                    binding.llSummaryDetails.tvValue.text = DateUtils.convertDateTimeToDate(
                        glucoseDateTime,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        DateUtils.DATE_FORMAT_MMMddyyyy
                    )
                }else{
                    binding.llSummaryDetails.tvValue.text = DateUtils.convertDateTimeToDate(
                        glucoseDateTime,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        DateUtils.DATE_FORMAT_ddMMMyyyy
                    )
                }
            }

            binding.llSummaryDetails.tvValue.text =
                if (glucoseValue != null) "${CommonUtils.getDecimalFormatted(glucoseValue)} ${getGlucoseUnit(glucoseUnit, false)}" else "-"
            setSymptoms(symptoms?.joinToString(separator = ", ") ?: "")
        }?: kotlin.run {
            binding.llSummaryDetails.tvDate.text = getString(R.string.separator_hyphen)
            binding.llSummaryDetails.tvValue.text = getString(R.string.separator_hyphen)
            binding.llSummaryDetails.tvSymptomValue.text = getString(R.string.separator_hyphen)
        }
    }

    private fun renderBGLogsToGraph(log: BloodGlucoseListResponse) {
        log.glucoseLogList?.let { bpLogs ->
            val filteredValue = bpLogs.filter { it.glucoseType != null }
            if (filteredValue.isNotEmpty()) {
                hideNoRecordView()
                val bundle = Bundle().apply {
                    putString(TAG, BG_TAG)
                    putSerializable(IntentConstants.graphDetails, log)
                }
                binding.tvLineOne.text = DefinedParams.RBS
                binding.tvLineTwo.text = DefinedParams.FBS
                replaceFragmentInId<AssessmentHistoryGraph>(bundle = bundle)
            } else {
                showNoRecordView()
            }
        } ?: kotlin.run {
            showNoRecordView()
        }
    }

    private fun getValues(
        forward: Boolean? = null,
        loadNextSet: Boolean = false,
        refreshDetails: Boolean = false
    ) {
        SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
            viewModel.patientId?.let {
                val request = AssessmentListRequest(
                    it,
                    true,
                    limit = DefinedParams.GraphPageLimit,
                    sortField = if (isBPSummary) DefinedParams.BPTakenOn else DefinedParams.BGTakenOn,
                    tenantId = siteEntity.tenantId
                )
                if (isBPSummary) {
                    requestBPDetails(request, forward, refreshDetails, loadNextSet)
                } else {
                    when {
                        forward == null -> {
                            viewModel.totalBGCount = 0
                        }
                        forward -> {
                            viewModel.totalBGCount = viewModel.totalBGCount - 1
                        }
                        else -> {
                            viewModel.totalBGCount = viewModel.totalBGCount + 1
                        }
                    }
                    request.skip = viewModel.totalBGCount * DefinedParams.GraphPageLimit
                    viewModel.getPatientBloodGlucoseList(requireContext(),request)
                }
            }
        }
    }

    private fun requestBPDetails(
        request: AssessmentListRequest,
        forward: Boolean?,
        refreshDetails: Boolean,
        loadNextSet: Boolean
    ) {
        if(refreshDetails)
            viewModel.getAssessmentPatientDetails(requireContext())

        if (loadNextSet) {
            when {
                forward == null -> {
                    viewModel.totalBPCount = 0
                }
                forward -> {
                    viewModel.totalBPCount = viewModel.totalBPCount - 1
                }
                else -> {
                    viewModel.totalBPCount = viewModel.totalBPCount + 1
                }
            }
            request.skip = viewModel.totalBPCount * DefinedParams.GraphPageLimit
            viewModel.getPatientBPLogListForGraph(requireContext(),request, forward)
        }
    }

    private fun initializeViews() {
        if (isBPSummary) {
            binding.cardTitle.text = getString(R.string.blood_pressure)
            binding.llSummaryDetails.tvValueLbl.text = getString(R.string.bp_value)
        } else {
            binding.cardTitle.text = getString(R.string.blood_glucose)
            binding.llSummaryDetails.tvValueLbl.text = getString(R.string.blood_glucose_value)
        }

        binding.llSummaryDetails.tvValue.text = getString(R.string.separator_hyphen)

        binding.llSummaryDetails.tvAssessmentDateLbl.text = getString(R.string.last_assessment_date)
        binding.llSummaryDetails.tvDate.text = getString(R.string.separator_hyphen)

        binding.llSummaryDetails.tvSymptomsLbl.text = getString(R.string.symptoms)
        binding.llSummaryDetails.tvSymptomValue.text = getString(R.string.separator_hyphen)

        binding.llSummaryDetails.ivGraphNext.safeClickListener(this)
        binding.llSummaryDetails.ivGraphPrevious.safeClickListener(this)
        binding.llSummaryDetails.ivGraphNext.tag = isBPSummary
        binding.llSummaryDetails.ivGraphPrevious.tag = isBPSummary

        val adapter = CustomSpinnerAdapter(requireContext())
        val dropDownList = ArrayList<Map<String, Any>>()
        dropDownList.add(
            hashMapOf(
                DefinedParams.NAME to DefinedParams.RBS_FBS,
                DefinedParams.ID to MedicalReviewConstant.fbs_rbs_code
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.RBS,
                DefinedParams.ID to MedicalReviewConstant.rbs_code
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.FBS,
                DefinedParams.ID to MedicalReviewConstant.fbs_code
            )
        )
        adapter.setData(dropDownList)
        binding.spinnerRbsFbs.adapter = adapter
        binding.spinnerRbsFbs.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    adapterView: AdapterView<*>?,
                    view: View?,
                    pos: Int,
                    itemId: Long
                ) {
                    logFirebaseEvent(FirebaseEventConstants.mp_bg_graph_drop_down)
                    val selectedItem = adapter.getData(position = pos)
                    if (selectedItem != null && selectedItem.containsKey(DefinedParams.ID)) {
                        viewModel.selectedBGDropDown.value = selectedItem[DefinedParams.ID] as Int
                    } else {
                        viewModel.selectedBGDropDown.value = 3
                    }
                }

                override fun onNothingSelected(p0: AdapterView<*>?) {
                    /**
                     * this method is not used
                     */
                }

            }

        if (!isBPSummary) {
            binding.spinnerRbsFbs.visibility = View.VISIBLE
        } else {
            binding.spinnerRbsFbs.visibility = View.INVISIBLE
        }

        binding.btnAddNewReading.safeClickListener(this)
    }

    companion object {
        const val BP_TAG = "BPSummaryFragment"
        const val BG_TAG = "BGSummaryFragment"
        const val TAG = "TAG"

        @JvmStatic
        fun newInstance() = AssessmentHistoryFragment()
    }

    private inline fun <reified fragment : Fragment> replaceFragmentInId(
        id: Int? = null,
        bundle: Bundle? = null,
        tag: String? = null
    ) {
        childFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(
                id ?: binding.llGraph.id,
                args = bundle,
                tag = tag
            )
        }
    }

    private fun showNoRecordView() {
        binding.llGraph.visibility = View.GONE
        binding.tvNoData.visibility = View.VISIBLE
        binding.llSummaryHolder.visibility = View.INVISIBLE
    }

    private fun hideNoRecordView() {
        binding.llGraph.visibility = View.VISIBLE
        binding.tvNoData.visibility = View.GONE
        binding.llSummaryHolder.visibility = View.VISIBLE
    }

    override fun onClick(view: View) {
        when (view.id) {

            R.id.ivGraphNext -> {
                getValues(true)
            }

            R.id.ivGraphPrevious -> {
                getValues(false)
            }
            R.id.btnAddNewReading -> {
                if (isBPSummary) {
                    BloodPressureVitalsDialog.newInstance().show(
                        childFragmentManager,
                        BloodPressureVitalsDialog.TAG
                    )
                } else {
                    BloodGlucoseReadingDialog.newInstance().show(
                        childFragmentManager,
                        BloodGlucoseReadingDialog.TAG
                    )
                }
            }
        }
    }
}
