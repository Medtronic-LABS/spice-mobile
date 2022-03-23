package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.ViewUtil.showDatePicker
import com.mdtlabs.ncd.data.model.LabTestModel
import com.mdtlabs.ncd.databinding.AddLabTestResultBinding
import com.mdtlabs.ncd.ui.medicalreview.adapter.LabTestResultsAdapter
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.LabTestViewModel

class AddLabTestResultDialog(private val labTestModel: LabTestModel) : DialogFragment(),
    View.OnClickListener {

    private lateinit var binding: AddLabTestResultBinding
    private lateinit var resultsAdapter: LabTestResultsAdapter
    private val viewModel: LabTestViewModel by activityViewModels()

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

    }

    fun showLoading() {
        binding.loadingProgress?.visibility = View.VISIBLE
    }

    fun hideLoading() {
        binding.loadingProgress?.visibility = View.GONE
    }

    private fun setListeners() {
        binding.btnSave.setOnClickListener(this)
        binding.btnCancel.setOnClickListener(this)
        binding.btnClose.setOnClickListener(this)
        binding.tvTestedOn.setOnClickListener(this)
    }

    private fun setAdapterViews() {
        val layoutManager = FlexboxLayoutManager(context)
        layoutManager.flexDirection = FlexDirection.ROW
        layoutManager.justifyContent = JustifyContent.FLEX_START
        layoutManager.flexWrap = FlexWrap.WRAP
        binding.rvResults.layoutManager = layoutManager
        binding.rvResults.adapter = resultsAdapter
    }

    private fun initializeViews() {
        resultsAdapter = LabTestResultsAdapter()
        labTestModel.patient_labtest_results?.let { resultsAdapter.setData(it) }
        binding.tvTestName.text = labTestModel.labtest_name ?: "-"
        binding.tvTestedOnLbl.markMandatory()
    }


    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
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

        if(binding.tvTestedOn.text.isNullOrEmpty())
        {
            isValid = false
            binding.tvTestedOnError.visibility = View.VISIBLE
        }
        else
            binding.tvTestedOnError.visibility = View.GONE

        if(!resultsAdapter.validateInputs())
            isValid = false

        if(isValid)
        {
        }
    }

    private fun showDatePickerDialog() {
        var yearMonthDate : Triple<Int?,Int?,Int?>? = null

        if(!binding.tvTestedOn.text.isNullOrEmpty())
            yearMonthDate = DateUtils.getYearMonthAndDate(binding.tvTestedOn.text.toString())

        showDatePicker(
            context = requireContext(),
            disableFutureDate = true,
            year = yearMonthDate?.first, month = yearMonthDate?.second, date = yearMonthDate?.third
        ) { _, year, month, dayOfMonth ->
            val stringDate = "$dayOfMonth-$month-$year"
            binding.tvTestedOn.text =
                DateUtils.convertDateTimeToDate(stringDate, DateUtils.DATE_FORMAT_ddMMyyyy, DateUtils.DATE_FORMAT_ddMMMyyyy)
        }
    }
}