package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.appextensions.setError
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.ViewUtil.showDatePicker
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.LabTestModel
import com.mdtlabs.ncd.databinding.AddLabTestResultBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.RoleConstant
import com.mdtlabs.ncd.ui.medicalreview.adapter.LabTestResultsAdapter
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.LabTestViewModel

class AddLabTestResultDialog(
    private val labTestModel: LabTestModel,
    private val isFromTechnicianLogin: Boolean = false
) : DialogFragment(),
    View.OnClickListener {

    private lateinit var binding: AddLabTestResultBinding
    private lateinit var resultsAdapter: LabTestResultsAdapter
    private val viewModel: LabTestViewModel by activityViewModels()
    private var datePickerDialog: DatePickerDialog? = null

    companion object {
        const val TAG = "AddLabTestResultDialog"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = AddLabTestResultBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeViews()
        setListeners()
        setAdapterViews()
        attachObservers()
    }

    private fun attachObservers() {
        viewModel.createResultResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    viewModel.createResultResponse.setError()
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.results_added_successfully),
                        Toast.LENGTH_SHORT
                    ).show()
                    viewModel.getLabTestList(isFromTechnicianLogin)
                    dismiss()
                }
            }
        }
    }

    fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }

    private fun setListeners() {
        binding.btnSave.setOnClickListener(this)
        binding.btnCancel.setOnClickListener(this)
        binding.btnClose.setOnClickListener(this)
        binding.tvTestedOn.setOnClickListener(this)
    }

    private fun setAdapterViews() {
        val spanCount = if(resources.getBoolean(R.bool.isLargeTablet)) 2 else 1
        val layoutManager = GridLayoutManager(requireContext(), spanCount, RecyclerView.VERTICAL, false)
        binding.rvResults.layoutManager = layoutManager
        binding.rvResults.adapter = resultsAdapter
    }

    private fun initializeViews() {
        resultsAdapter = LabTestResultsAdapter(labTestModel.labtest_name)
        labTestModel.patient_labtest_results?.let { resultsAdapter.setData(it, getUnitsMap()) }
        binding.tvTestName.text = labTestModel.labtest_name ?: "-"
        binding.tvTestedOnLbl.markMandatory()
    }

    private fun getUnitsMap(): ArrayList<HashMap<String, Any>> {
        val unitList = ArrayList<HashMap<String, Any>>()
        viewModel.labTestUnitList.forEach { entity ->
            val hashMap = HashMap<String, Any>()
            hashMap[DefinedParams.ID] = entity._id
            hashMap[DefinedParams.NAME] = entity.unit
            unitList.add(hashMap)
        }

        return unitList
    }


    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        dialog?.window?.attributes?.windowAnimations = R.style.dialogEnterExitAnimation
    }

    override fun onClick(mView: View?) {
        when (mView?.id) {
            binding.btnSave.id -> {
                validateInputs()
            }

            binding.btnCancel.id, binding.btnClose.id -> {
                dismiss()
            }

            binding.tvTestedOn.id -> showDatePickerDialog()
        }
    }

    private fun validateInputs() {
        var isValid = true

        if (binding.tvTestedOn.text.isNullOrEmpty()) {
            isValid = false
            binding.tvTestedOnError.visibility = View.VISIBLE
        } else
            binding.tvTestedOnError.visibility = View.GONE

        if (!resultsAdapter.validateInputs())
        {
            Toast.makeText(requireContext(), getString(R.string.please_check_your_inputs), Toast.LENGTH_SHORT).show()
            isValid = false
        }

        if (isValid) {
            val request = HashMap<String, Any>()
            request[DefinedParams.Patient_LabTest_Results] = resultsAdapter.getResultsList()
            request[DefinedParams.Patient_LabTest_Id] = labTestModel._id ?: ""
            SecuredPreference.getSelectedSiteEntity()?.tenantId?.let {
                request[DefinedParams.TenantId] = it
            }
            request[DefinedParams.Tested_On] = DateUtils.convertDateTimeToDate(
                binding.tvTestedOn.text.toString(),
                DateUtils.DATE_FORMAT_ddMMMyyyy,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssSSS
            )
            request[DefinedParams.Comment] = binding.etComment.text?.toString() ?: ""
            if(SecuredPreference.getSelectedSiteEntity()?.role == RoleConstant.PROVIDER)
                request[DefinedParams.Is_Reviewed] = true
            viewModel.createLabTestResult(request)
        }
    }

    private fun showDatePickerDialog() {
        var yearMonthDate: Triple<Int?, Int?, Int?>? = null

        if (!binding.tvTestedOn.text.isNullOrEmpty())
            yearMonthDate = DateUtils.getYearMonthAndDate(binding.tvTestedOn.text.toString())

        if (datePickerDialog == null) {
            datePickerDialog = showDatePicker(
                context = requireContext(),
                disableFutureDate = true,
                year = yearMonthDate?.first, month = yearMonthDate?.second, date = yearMonthDate?.third,
                cancelCallBack = { datePickerDialog = null }
            ) { _, year, month, dayOfMonth ->
                val stringDate = "$dayOfMonth-$month-$year"
                binding.tvTestedOn.text =
                    DateUtils.convertDateTimeToDate(
                        stringDate,
                        DateUtils.DATE_FORMAT_ddMMyyyy,
                        DateUtils.DATE_FORMAT_ddMMMyyyy
                    )
                datePickerDialog = null
            }
        }
    }
}