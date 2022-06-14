package com.medtroniclabs.spice.ui.medicalreview.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.common.CustomSpinnerAdapter
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.IntentConstants.IntentSelectedBGValue
import com.medtroniclabs.spice.common.MedicalReviewConstant
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.databinding.FragmentAssessmentHistoryBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseFragment
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import java.text.DecimalFormat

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
        viewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                }
                ResourceState.SUCCESS -> {
                    getValues()
                }
                ResourceState.ERROR -> {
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
                        loadBPValues(resourceState.data, resourceState.optionalData)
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
        binding.CenterProgress.visibility = View.GONE
    }

    private fun showGraphLoader() {
        binding.clGraph.visibility = View.GONE
        binding.CenterProgress.visibility = View.VISIBLE
    }

    private fun loadBPValues(bpLog: BPLogListResponse?, forward: Boolean?) {
        bpLog?.let {
            if (binding.ivGraphNext.tag == isBPSummary && binding.ivGraphPrevious.tag == isBPSummary) {
                binding.ivGraphNext.isEnabled = bpLog.skip != 0
                binding.ivGraphPrevious.isEnabled =
                    viewModel.totalBPCount < (it.total / DefinedParams.PageLimit)

            }
            renderLatestBPLogDetails(it.lastest_bplog)
            renderBPLogsToGraph(it)
        }
    }

    private fun renderLatestBPLogDetails(latestBPLog: BPResponse?) {
        latestBPLog?.apply {
            binding.llLastAssessment.tvValue.text = DateUtils.convertDateTimeToDate(
                created_at,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                DateUtils.DATE_FORMAT_ddMMMyyyy
            )
            val df = DecimalFormat("###.#")
            binding.llValue.tvValue.text = getString(
                R.string.average_mmhg_string,
                df.format(avg_systolic),
                df.format(avg_diastolic)
            )

            val symptoms = symptoms?.joinToString(separator = ", ") ?: ""
            binding.llSymptoms.tvValue.text = if (symptoms.isNotEmpty()) symptoms else "-"
        }
    }

    private fun renderBPLogsToGraph(log: BPLogListResponse) {
        log.data?.let { bpLogs ->
            if (bpLogs.isNotEmpty()) {
                hideNoRecordView()
                val bundle = Bundle().apply {
                    putString(TAG, BP_TAG)
                    putSerializable(IntentConstants.graphDetails, log)
                }
                var dataSetOneTitle = ""
                var dataSetTwoTitle = ""
                log.bp_threshold?.let {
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
            if (binding.ivGraphNext.tag == isBPSummary && binding.ivGraphPrevious.tag == isBPSummary) {
                binding.ivGraphNext.isEnabled = it.skip != 0
                binding.ivGraphPrevious.isEnabled =
                    viewModel.totalBGCount < (it.total / DefinedParams.PageLimit)
            }
            renderLatestBGLogDetails(data.latest_glucoselog)
            renderBGLogsToGraph(it)
        }
    }

    private fun renderLatestBGLogDetails(latestGlucoseLog: BloodGlucose?) {
        latestGlucoseLog?.apply {
            if (created_at != null) {
                binding.llLastAssessment.tvValue.text = DateUtils.convertDateTimeToDate(
                    created_at,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                )
            }

            binding.llValue.tvValue.text = if (glucose_value != null)
                getString(R.string.unit_mmol_l, glucose_value) else "-"

            val symptoms = symptoms?.joinToString(separator = ", ") ?: ""
            binding.llSymptoms.tvValue.text = if (symptoms.isNotEmpty()) symptoms else "-"
        }
    }

    private fun renderBGLogsToGraph(log: BloodGlucoseListResponse) {
        log.data?.let { bpLogs ->
            val filteredValue = bpLogs.filter { it.glucose_type != null }
            if (filteredValue.isNotEmpty()) {
                hideNoRecordView()
                val bundle = Bundle().apply {
                    putString(TAG, BG_TAG)
                    putSerializable(IntentConstants.graphDetails, log)
                }
                var dataSetOneTitle = ""
                var dataSetTwoTitle = ""
                log.glucose_threshold?.let {
                    dataSetOneTitle = "RBS: ${it.rbs} (Optimal)"
                    dataSetTwoTitle = "FBS: ${it.fbs} (Optimal)"
                }
                binding.tvLineOne.text = getString(R.string.rbs)
                binding.tvLineTwo.text = getString(R.string.fbs)
                replaceFragmentInId<AssessmentHistoryGraph>(bundle = bundle)
            } else {
                showNoRecordView()
            }
        } ?: kotlin.run {
            showNoRecordView()
        }
    }

    private fun getValues(forward: Boolean? = null) {
        SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
            viewModel.patientId?.let {
                val request = AssessmentListRequest(
                    it, siteEntity.tenantId, true, limit = DefinedParams.PageLimit,
                    SortRequestObject(1)
                )
                if (isBPSummary) {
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
                    request.skip = viewModel.totalBPCount * DefinedParams.PageLimit
                    viewModel.getPatientBPLogList(request, forward)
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
                    request.skip = viewModel.totalBGCount * DefinedParams.PageLimit
                    viewModel.getPatientBloodGlucoseList(request)
                }
            }
        }
    }

    private fun initializeViews() {
        if (isBPSummary) {
            binding.cardTitle.text = getString(R.string.blood_pressure)
            binding.llValue.tvKey.text = getString(R.string.bp_value)
        } else {
            binding.cardTitle.text = getString(R.string.blood_glucose)
            binding.llValue.tvKey.text = getString(R.string.blood_glucose_value)
        }
        binding.llValue.tvRowSeparator.text = getString(R.string.separator_colon)
        binding.llValue.tvValue.text = getString(R.string.hypen_symbol)

        binding.llLastAssessment.tvKey.text = getString(R.string.last_assessment_date)
        binding.llLastAssessment.tvRowSeparator.text = getString(R.string.separator_colon)
        binding.llLastAssessment.tvValue.text = getString(R.string.hypen_symbol)

        binding.llSymptoms.tvKey.text = getString(R.string.symptoms)
        binding.llSymptoms.tvRowSeparator.text = getString(R.string.separator_colon)
        binding.llSymptoms.tvValue.text = getString(R.string.hypen_symbol)

        binding.ivGraphNext.setOnClickListener(this)
        binding.ivGraphPrevious.setOnClickListener(this)
        binding.ivGraphNext.tag = isBPSummary
        binding.ivGraphPrevious.tag = isBPSummary
        if (!isBPSummary) {
            binding.spinnerRbsFbs.visibility = View.VISIBLE
            val adapter = CustomSpinnerAdapter(requireContext())
            val dropDownList = ArrayList<Map<String, Any>>()
            dropDownList.add(
                hashMapOf<String, Any>(
                    DefinedParams.NAME to MedicalReviewConstant.FBS_RBS,
                    DefinedParams.ID to MedicalReviewConstant.fbs_rbs_code
                )
            )
            dropDownList.add(
                hashMapOf<String, Any>(
                    DefinedParams.NAME to MedicalReviewConstant.FBS,
                    DefinedParams.ID to MedicalReviewConstant.fbs_code
                )
            )
            dropDownList.add(
                hashMapOf<String, Any>(
                    DefinedParams.NAME to MedicalReviewConstant.RBS,
                    DefinedParams.ID to MedicalReviewConstant.rbs_code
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
                        val selectedItem = adapter.getData(position = pos)
                        if (selectedItem != null && selectedItem.containsKey(DefinedParams.ID)) {
                            viewModel.selectedBGDropDown.value = selectedItem[DefinedParams.ID] as Int
                        } else {
                            viewModel.selectedBGDropDown.value = 3
                        }
                    }

                    override fun onNothingSelected(p0: AdapterView<*>?) {
                    }

                }
        } else {
            binding.spinnerRbsFbs.visibility = View.GONE
        }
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
        binding.llGraph.visibility = View.INVISIBLE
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
        }
    }
}
