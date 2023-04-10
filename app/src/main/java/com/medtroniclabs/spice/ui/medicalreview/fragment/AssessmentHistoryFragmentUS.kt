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
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.CustomSpinnerAdapter
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.MedicalReviewConstant
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.databinding.FragmentAssessmentHistoryUsBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils.getGlucoseUnit
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseFragment
import com.medtroniclabs.spice.ui.MySpannable
import com.medtroniclabs.spice.ui.medicalreview.dialog.BloodGlucoseReadingDialog
import com.medtroniclabs.spice.ui.medicalreview.dialog.BloodPressureVitalsDialog
import com.medtroniclabs.spice.ui.medicalreview.dialog.SymptomsDialog
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel

class AssessmentHistoryFragmentUS : BaseFragment(), View.OnClickListener {
    private var isBPSummary: Boolean = false
    private lateinit var binding: FragmentAssessmentHistoryUsBinding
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
        binding = FragmentAssessmentHistoryUsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeViews()
        attachObservers()
    }

    private fun attachObservers() {
        viewModel.onBPValueSelectedObserver.observe(viewLifecycleOwner) { model ->
            if(isBPSummary){
                handleNextPreviousButton(model.index, model.size)
                model.bpResponse?.let {
                    renderLatestBPLogDetails(it)
                }
            }
        }
        viewModel.onBGValueSelectedObserver.observe(viewLifecycleOwner) { model ->
            if (!isBPSummary) {
                handleNextPreviousButton(model.index, model.size)
                model.bgResponse?.let {
                    renderLatestBGLogDetails(it)
                }
            }
        }

        viewModel.selectedBGDropDown.observe(viewLifecycleOwner) { num ->
            if (!isBPSummary) {
                viewModel.patientBloodGlucoseListResponse.value?.data?.let { response ->
                    response.glucoseLogList?.let { logList ->
                        var type: String? = null
                        when (num) {
                            MedicalReviewConstant.fbs_code -> type = DefinedParams.fbs
                            MedicalReviewConstant.rbs_code -> type = DefinedParams.rbs
                            MedicalReviewConstant.hba1c_code -> type = DefinedParams.HbA1c
                            MedicalReviewConstant.fbs_rbs_code -> type = DefinedParams.RBS_FBS
                        }
                        if (type != null) {
                            val haveData = when(type)
                            {
                                DefinedParams.RBS_FBS -> logList.filter { (it.glucoseType?.isNotEmpty() == true && it.glucoseType.isNotBlank()) }
                                DefinedParams.HbA1c -> logList.filter { (it.hba1c?.isNotEmpty() == true && it.hba1c.isNotBlank()) }
                                else -> logList.filter { it.glucoseType == type }
                            }
                            if (haveData.isNotEmpty())
                            {
                                handleNextPreviousButton(haveData.size -1, haveData.size)
                                renderLatestBGLogDetails(haveData[haveData.size-1])
                            }
                            else
                            {
                                handleNextPreviousButton(0, -1)
                                renderLatestBGLogDetails(null)
                            }
                        } else
                        {
                            handleNextPreviousButton(logList.size -1, logList.size)
                            renderLatestBGLogDetails(if (logList.size - 1 >= 0) logList[logList.size - 1] else null)
                        }
                    }
                }
            }
        }

        viewModel.refreshGraphDetails.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    getValues(refreshDetails = true, loadNextSet = true)
                }
                else -> {
                    //Invoked if response state is not success
                }
            }
        }
        viewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    getValues(refreshDetails = true, loadNextSet = true)
                }
                else -> {
                    //Invoked if response state is not success
                }
            }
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
            it.total?.let { total ->
                viewModel.totalBPTotalCount = total
            }
            it.latestBpLog?.let { latest ->
                viewModel.latestBpLogResponse = latest
            }
            val size = bpLog.bpLogList?.size ?: -1
            handleNextPreviousButton(if (size > 0) size-1 else size, size)
            renderLatestBPLogDetails(viewModel.latestBpLogResponse)
            renderBPLogsToGraph(it)
        }
    }

    private fun renderLatestBPLogDetails(latestBPLog: BPResponse?) {
        binding.llSummaryDetails.tvAssessmentDateLbl.tag = null
        binding.llSummaryDetails.tvSymptomsLbl.tag = null
        latestBPLog?.apply {
            binding.llSummaryDetails.tvAssessmentDateLbl.tag = _id
            binding.llSummaryDetails.tvDate.text = DateUtils.convertDateTimeToDate(
                bpTakenOn,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                DateUtils.DATE_FORMAT_MMMddyyyy
            ).ifEmpty { getString(R.string.separator_hyphen) }
            binding.llSummaryDetails.tvValue.text = getString(
                R.string.average_mmhg_string,
                CommonUtils.getDecimalFormatted(avgSystolic),
                CommonUtils.getDecimalFormatted(avgDiastolic)
            )
            val symptomString = symptoms?.joinToString(separator = ", ") ?: ""
            binding.llSummaryDetails.tvSymptomsLbl.tag = symptomString
            setSymptoms(symptomString)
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
                                binding.llSummaryDetails.tvSymptomsLbl.tag as? String? ?: "",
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
            var bgList: List<BloodGlucose>? = null
            val selectedDropDown = viewModel.selectedBGDropDown.value

            if (selectedDropDown == MedicalReviewConstant.hba1c_code) {
                it.glucoseLogList?.filter { it.hba1c?.isNotEmpty() == true && it.hba1c.isNotBlank() }
                    ?.let { list ->
                        bgList = list
                    }
            } else {
                it.glucoseLogList?.filter { it.glucoseType?.isNotEmpty() == true }?.let { list ->
                    bgList = list
                }
            }

            if(bgList.isNullOrEmpty()) {
                it.glucoseLogList?.filter { it.hba1c?.isNotEmpty() == true && it.hba1c.isNotBlank() }
                    ?.let { list ->
                        bgList = list
                    }
                if (!bgList.isNullOrEmpty()) {
                    val spinnerIndex =
                        (binding.spinnerRbsFbs.adapter as? CustomSpinnerAdapter)?.getIndexOfItemByName(
                            DefinedParams.HbA1c
                        )
                    if (spinnerIndex != null && spinnerIndex >= 0)
                        binding.spinnerRbsFbs.setSelection(spinnerIndex)
                }
                else
                    renderList(bgList)
            }
            else
                renderList(bgList)

            renderBGLogsToGraph(bgList, it)
        }
    }

    private fun renderList(
        bgList: List<BloodGlucose>?
    ) {
        val size = bgList?.size ?: -1
        handleNextPreviousButton(if (size > 0) size - 1 else size, size)
        renderLatestBGLogDetails(if (size - 1 >= 0) bgList?.get(size - 1) else null)
    }

    private fun renderLatestBGLogDetails(latestGlucoseLog: BloodGlucose?) {
        latestGlucoseLog?.apply {
            binding.llSummaryDetails.tvAssessmentDateLbl.tag = _id
            if (glucoseDateTime != null) {
                binding.llSummaryDetails.tvDate.text = DateUtils.convertDateTimeToDate(
                    glucoseDateTime,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_MMMddyyyy
                )
            } else if (viewModel.selectedBGDropDown.value == MedicalReviewConstant.hba1c_code) {
                binding.llSummaryDetails.tvDate.text = DateUtils.convertDateTimeToDate(hba1cDateTime,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_MMMddyyyy)
            } else {
                binding.llSummaryDetails.tvDate.text = getString(R.string.separator_hyphen)
            }
            if (viewModel.selectedBGDropDown.value == MedicalReviewConstant.hba1c_code){
                binding.llSummaryDetails.tvValueLbl.text = getString(R.string.hba1c_value)
                binding.llSummaryDetails.tvValue.text =
                    if (hba1c != null) "${CommonUtils.getDecimalFormatted(hba1c)} ${
                        getGlucoseUnit(
                            hba1cUnit,
                            true
                        )
                    }" else getString(R.string.separator_hyphen)
            } else {
                binding.llSummaryDetails.tvValueLbl.text = getString(R.string.blood_glucose_value)
                binding.llSummaryDetails.tvValue.text =
                    if (glucoseValue != null) "${CommonUtils.getDecimalFormatted(glucoseValue)} ${
                        getGlucoseUnit(
                            glucoseUnit,
                            true
                        )
                    }" else getString(R.string.separator_hyphen)
            }
            val symptomString = symptoms?.joinToString(separator = ", ") ?: ""
            binding.llSummaryDetails.tvSymptomsLbl.tag = symptomString
            setSymptoms(symptomString)
        } ?: kotlin.run {
            binding.llSummaryDetails.tvAssessmentDateLbl.tag = null
            binding.llSummaryDetails.tvDate.text = getString(R.string.separator_hyphen)
            if (viewModel.selectedBGDropDown.value == MedicalReviewConstant.hba1c_code)
                binding.llSummaryDetails.tvValueLbl.text = getString(R.string.hba1c_value)
            else
                binding.llSummaryDetails.tvValueLbl.text = getString(R.string.blood_glucose_value)
            binding.llSummaryDetails.tvValue.text = getString(R.string.separator_hyphen)
            binding.llSummaryDetails.tvSymptomValue.text = getString(R.string.separator_hyphen)
            binding.llSummaryDetails.tvSymptomsLbl.tag = null
        }
    }

    private fun renderBGLogsToGraph(
        glucoseLogList: List<BloodGlucose>?,
        bloodGlucoseListResponse: BloodGlucoseListResponse) {
        glucoseLogList?.let { bpLogs ->
            if (bpLogs.isNotEmpty()) {
                hideNoRecordView()
                val bundle = Bundle().apply {
                    putString(TAG, BG_TAG)
                    putSerializable(IntentConstants.graphDetails, bloodGlucoseListResponse)
                }
                binding.tvLineOne.text = DefinedParams.RBS
                binding.tvLineTwo.text = DefinedParams.FBS
                binding.tvLineThree.text = DefinedParams.HbA1c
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
                } else
                    requestBGDetails(request, forward, loadNextSet)
            }
        }
    }

    private fun requestBGDetails(
        request: AssessmentListRequest,
        forward: Boolean?,
        loadNextSet: Boolean
    ) {
        if (loadNextSet) {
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
            viewModel.getPatientBloodGlucoseList(requireContext(), request)
        }
        else
            updateFooterDetails(forward)
    }

    private fun requestBPDetails(
        request: AssessmentListRequest,
        forward: Boolean?,
        refreshDetails: Boolean,
        loadNextSet: Boolean
    ) {
        if (refreshDetails)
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
            viewModel.getPatientBPLogListForGraph(requireContext(), request, forward)
        } else {
            updateFooterDetails(forward)
        }
    }

    private fun updateFooterDetails(forward: Boolean?) {
        if (forward != null) {
            val tag = binding.llSummaryDetails.tvAssessmentDateLbl.tag as? Long?
            tag?.let {
                if (tag >= 0) {
                    val fragment =
                        childFragmentManager.findFragmentById(binding.llGraph.id) as? AssessmentHistoryGraph
                    fragment?.let {
                        val graphModel = fragment.getItemList()
                        var graphList: ArrayList<*>? = null
                        (graphModel as? BPLogListResponse)?.bpLogList?.let { list ->
                            graphList = list
                        }
                        (graphModel as? BloodGlucoseListResponse)?.glucoseLogList?.let { list ->
                            val code = viewModel.selectedBGDropDown.value
                            when (code) {
                                MedicalReviewConstant.fbs_rbs_code -> list.filter { (it.glucoseType?.equals(DefinedParams.FBS, ignoreCase = true) == true)|| (it.glucoseType?.equals(DefinedParams.RBS,true)==true) }.let {
                                    graphList = ArrayList(it)
                                    }
                                MedicalReviewConstant.hba1c_code -> list.filter { (it.hba1c?.isNotEmpty() == true && it.hba1c.isNotBlank()) }.let {
                                    graphList = ArrayList(it)
                                }
                                MedicalReviewConstant.fbs_code -> list.filter { it.glucoseType?.equals(DefinedParams.FBS,ignoreCase = true) == true }.let {
                                    graphList = ArrayList(it)
                                }
                                MedicalReviewConstant.rbs_code -> list.filter { it.glucoseType?.equals(DefinedParams.RBS,ignoreCase = true) == true }.let {
                                    graphList = ArrayList(it)
                                }
                                else -> graphList = list
                            }
                        }
                        graphList?.let { list ->
                            processBPAndBG(tag, list) { index ->
                                if (forward && index >= (list.size - 1))
                                    return@processBPAndBG
                                else if (!forward && index <= 0)
                                    return@processBPAndBG
                                updateViews(list, index, fragment, forward)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun updateViews(
        graphList: java.util.ArrayList<*>,
        index: Int,
        fragment: AssessmentHistoryGraph,
        forward: Boolean
    ) {
        val itemIndex = if (forward) index + 1 else index - 1
        val item = graphList[itemIndex]
        val graphPos = when {
            isBPSummary -> 0
            viewModel.selectedBGDropDown.value == MedicalReviewConstant.fbs_rbs_code -> {
                if((item as? BloodGlucose)?.glucoseType.equals(DefinedParams.FBS, ignoreCase = true)) 1
                else 0
            }
            else -> 0
        }

        handleNextPreviousButton(itemIndex, graphList.size)
        if (isBPSummary && item is BPResponse)
        {
            fragment.graphSetSelection(itemIndex, graphPos)
            renderLatestBPLogDetails(item)
        }
        else if (!isBPSummary && item is BloodGlucose) {
            fragment.graphSetSelection(itemIndex, graphPos, isBG = true, itemId = item._id)
            renderLatestBGLogDetails(item)
        }
    }

    private fun processBPAndBG(tag:Long, list: ArrayList<*>?,callback: ((index:Int)->Unit)) {
        list?.indexOfFirst { (it is BPResponse && it._id == tag) || (it is BloodGlucose && it._id == tag) }?.let {
            callback.invoke(it)
        }
    }

    private fun handleNextPreviousButton(index: Int, size: Int) {
        if (size > 0) {
            binding.llSummaryDetails.ivGraphPrevious.isEnabled =
                ((index - 1) >= 0 && (index - 1) < (size - 1))
            binding.llSummaryDetails.ivGraphNext.isEnabled =
                ((index + 1) > 0 && (index + 1) < size)
        } else {
            binding.llSummaryDetails.ivGraphPrevious.isEnabled = false
            binding.llSummaryDetails.ivGraphNext.isEnabled = false
        }
    }

    private fun processBPGraphSelection(model: Any) {
        (model as? BPLogListResponse)?.bpLogList?.let { list ->
            val focusedItem = binding.llSummaryDetails.tvAssessmentDateLbl.tag as? Long?
            focusedItem?.let {
                list.indexOfFirst { it._id == focusedItem }.let {
                    if (it == 0) {

                    }
                }
            }
        }
    }

    private fun initializeViews() {
        if (isBPSummary) {
            binding.cardTitle.text = getString(R.string.blood_pressure)
            binding.llSummaryDetails.tvValueLbl.text = getString(R.string.bp_value)
        } else {
            binding.cardTitle.text = getString(R.string.blood_glucose)
            binding.llSummaryDetails.tvValueLbl.text = getString(R.string.blood_glucose_value)
            binding.lineThreeView.visibility = View.VISIBLE
            binding.tvLineThree.visibility= View.VISIBLE
        }

        binding.llSummaryDetails.tvValue.text = getString(R.string.separator_hyphen)

        binding.llSummaryDetails.tvAssessmentDateLbl.text =
            getString(R.string.last_assessment_date)
        binding.llSummaryDetails.tvDate.text = getString(R.string.separator_hyphen)

        binding.llSummaryDetails.tvSymptomsLbl.text = getString(R.string.symptoms)
        binding.llSummaryDetails.tvSymptomValue.text = getString(R.string.separator_hyphen)

        binding.llSummaryDetails.ivGraphNext.safeClickListener(this)
        binding.llSummaryDetails.ivGraphPrevious.safeClickListener(this)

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
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.HbA1c,
                DefinedParams.ID to MedicalReviewConstant.hba1c_code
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
                        viewModel.selectedBGDropDown.value =
                            selectedItem[DefinedParams.ID] as Int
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
