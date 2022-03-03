package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.text.InputFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.Validator
import com.mdtlabs.ncd.data.ui.BPModel
import com.mdtlabs.ncd.databinding.BpReadingLayoutBinding
import com.mdtlabs.ncd.databinding.DialogBloodPressureBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils
import com.mdtlabs.ncd.ui.customviews.DividerNCDItemDecoration
import com.mdtlabs.ncd.ui.medicalreview.model.BPResponse
import java.util.*
import kotlin.collections.ArrayList

class BPDialog: DialogFragment(), View.OnClickListener {

    private lateinit var binding: DialogBloodPressureBinding
    private lateinit var BPNewReadingBinding: BpReadingLayoutBinding
    private var isAddNewReading = false
    private lateinit var BPList: ArrayList<BPResponse>
    private var addNewBPModel: ArrayList<BPModel>? = null

    companion object {
        const val TAG = "BPDialog"
        fun newInstance(): BPDialog {
            return BPDialog()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogBloodPressureBinding.inflate(inflater, container, false)
        return binding.root
    }

    private fun initializeView() {
        binding.ivClose.setOnClickListener(this)
        binding.addNewLayout.btnDone.setOnClickListener(this)
        binding.addNewLayout.btnAddNew.setOnClickListener(this)
        BPList = ArrayList<BPResponse>()
        setAdapter(BPList)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.ivClose -> {
                dismiss()
            }
            R.id.btnDone -> {
                if (isAddNewReading) {
                    validateBPValues()
                } else {
                    dismiss()
                }
            }
            R.id.btnAddNew -> {
                hideShowBPView(false)
            }
        }
    }

    private fun setAdapter(BPList: ArrayList<BPResponse>) {
        binding.rvBPList.layoutManager = LinearLayoutManager(binding.root.context)
        binding.rvBPList.addItemDecoration(
            DividerNCDItemDecoration(activity, R.drawable.divider)
        )
        binding.rvBPList.adapter = BPAdapter(BPList)
    }

    private fun hideShowBPView(isHideBpView: Boolean) {
        if (isHideBpView) {
            isAddNewReading = false
            binding.headerDetails.visibility = View.VISIBLE
            binding.BPLayout.visibility = View.GONE
            binding.addNewLayout.btnAddNew.visibility = View.VISIBLE
            binding.BPLayout.removeAllViews()
        } else {
            isAddNewReading = true
            binding.headerDetails.visibility = View.GONE
            binding.BPLayout.visibility = View.VISIBLE
            binding.addNewLayout.btnAddNew.visibility = View.GONE
            BPNewReadingBinding = BpReadingLayoutBinding.inflate(LayoutInflater.from(context))
            binding.BPLayout.addView(BPNewReadingBinding.root)
            handleBPView()
        }
    }

    private fun handleBPView() {
        BPNewReadingBinding.tvSnoReadingTwo.isEnabled = false
        BPNewReadingBinding.etSystolicTwo.isEnabled = false
        BPNewReadingBinding.etDiastolicTwo.isEnabled = false
        BPNewReadingBinding.etPulseTwo.isEnabled = false
        BPNewReadingBinding.separatorRowTwo.isEnabled = false
        BPNewReadingBinding.tvSnoReadingThree.isEnabled = false
        BPNewReadingBinding.etSystolicThree.isEnabled = false
        BPNewReadingBinding.etDiastolicThree.isEnabled = false
        BPNewReadingBinding.etPulseThree.isEnabled = false
        BPNewReadingBinding.separatorRowThree.isEnabled = false
        BPNewReadingBinding.bpReadingThree.visibility = View.VISIBLE
        addNewBPModel = DefinedParams.getEmptyBPReading(3)
        val inputFilter = arrayListOf<InputFilter>()
        inputFilter.add(InputFilter.LengthFilter(3))
        if (inputFilter.isNotEmpty()) {
            BPNewReadingBinding.etSystolicOne.filters = inputFilter.toTypedArray()
            BPNewReadingBinding.etDiastolicOne.filters = inputFilter.toTypedArray()
            BPNewReadingBinding.etPulseOne.filters = inputFilter.toTypedArray()
            BPNewReadingBinding.etSystolicTwo.filters = inputFilter.toTypedArray()
            BPNewReadingBinding.etDiastolicTwo.filters = inputFilter.toTypedArray()
            BPNewReadingBinding.etPulseTwo.filters = inputFilter.toTypedArray()
            BPNewReadingBinding.etSystolicThree.filters = inputFilter.toTypedArray()
            BPNewReadingBinding.etDiastolicThree.filters = inputFilter.toTypedArray()
            BPNewReadingBinding.etPulseThree.filters = inputFilter.toTypedArray()
        }
        BPNewReadingBinding.etSystolicOne.addTextChangedListener {
            addNewBPModel?.let { list ->
                checkInputsAndEnableNextField(BPNewReadingBinding.tvSnoReading.text, list)
            }
        }
        BPNewReadingBinding.etDiastolicOne.addTextChangedListener {
            addNewBPModel?.let { list ->
                checkInputsAndEnableNextField(BPNewReadingBinding.tvSnoReading.text, list)
            }
        }
        BPNewReadingBinding.etPulseOne.addTextChangedListener {
            addNewBPModel?.let { list ->
                checkInputsAndEnableNextField(BPNewReadingBinding.tvSnoReading.text, list)
            }
        }

        BPNewReadingBinding.etSystolicTwo.addTextChangedListener {
            addNewBPModel?.let { list ->
                checkInputsAndEnableNextField(BPNewReadingBinding.tvSnoReadingTwo.text, list)
            }
        }
        BPNewReadingBinding.etDiastolicTwo.addTextChangedListener {
            addNewBPModel?.let { list ->
                checkInputsAndEnableNextField(BPNewReadingBinding.tvSnoReadingTwo.text, list)
            }
        }
        BPNewReadingBinding.etPulseTwo.addTextChangedListener {
            addNewBPModel?.let { list ->
                checkInputsAndEnableNextField(BPNewReadingBinding.tvSnoReadingTwo.text, list)
            }
        }
        BPNewReadingBinding.etSystolicThree.addTextChangedListener {
            addNewBPModel?.let { list ->
                checkInputsAndEnableNextField(BPNewReadingBinding.tvSnoReadingThree.text, list)
            }
        }
        BPNewReadingBinding.etDiastolicThree.addTextChangedListener {
            addNewBPModel?.let { list ->
                checkInputsAndEnableNextField(BPNewReadingBinding.tvSnoReadingThree.text, list)
            }
        }
        BPNewReadingBinding.etPulseThree.addTextChangedListener {
            addNewBPModel?.let { list ->
                checkInputsAndEnableNextField(BPNewReadingBinding.tvSnoReadingThree.text, list)
            }
        }
    }

    private fun checkInputsAndEnableNextField(
        text: CharSequence,
        list: ArrayList<BPModel>
    ) {
        when (text) {
            getString(R.string.sno_1) -> {
                val systolicReadingOne = BPNewReadingBinding.etSystolicOne.text?.toString()
                val diastolicReadingOne = BPNewReadingBinding.etDiastolicOne.text?.toString()
                val pulseReadingOne = BPNewReadingBinding.etPulseOne.text?.toString()
                if (list.size > 0) {
                    val model = list[0]
                    model.systolic = systolicReadingOne?.toDoubleOrNull()
                    model.diastolic = diastolicReadingOne?.toDoubleOrNull()
                    model.pulse = pulseReadingOne?.toDoubleOrNull()
                }
                if (!systolicReadingOne.isNullOrEmpty() && !diastolicReadingOne.isNullOrEmpty()) {
                    BPNewReadingBinding.tvSnoReadingTwo.isEnabled = true
                    BPNewReadingBinding.etSystolicTwo.isEnabled = true
                    BPNewReadingBinding.etDiastolicTwo.isEnabled = true
                    BPNewReadingBinding.etPulseTwo.isEnabled = true
                    BPNewReadingBinding.separatorRowTwo.isEnabled = true
                }

            }

            getString(R.string.sno_2) -> {
                val systolicReading = BPNewReadingBinding.etSystolicTwo.text?.toString()
                val diastolicReading = BPNewReadingBinding.etDiastolicTwo.text?.toString()
                val pulseReading = BPNewReadingBinding.etPulseTwo.text?.toString()
                if (list.size > 1) {
                    val model = list[1]
                    model.systolic = systolicReading?.toDoubleOrNull()
                    model.diastolic = diastolicReading?.toDoubleOrNull()
                    model.pulse = pulseReading?.toDoubleOrNull()
                }
                if (!systolicReading.isNullOrEmpty() && !diastolicReading.isNullOrEmpty()) {
                    BPNewReadingBinding.tvSnoReadingThree.isEnabled = true
                    BPNewReadingBinding.etSystolicThree.isEnabled = true
                    BPNewReadingBinding.etDiastolicThree.isEnabled = true
                    BPNewReadingBinding.etPulseThree.isEnabled = true
                    BPNewReadingBinding.separatorRowThree.isEnabled = true
                }
            }
            getString(R.string.sno_3) -> {
                val systolicReading = BPNewReadingBinding.etSystolicThree.text?.toString()
                val diastolicReading = BPNewReadingBinding.etDiastolicThree.text?.toString()
                val pulseReading = BPNewReadingBinding.etPulseThree.text?.toString()
                if (list.size > 2) {
                    val model = list[2]
                    model.systolic = systolicReading?.toDoubleOrNull()
                    model.diastolic = diastolicReading?.toDoubleOrNull()
                    model.pulse = pulseReading?.toDoubleOrNull()
                }
            }
        }
    }

    private fun hideErrorMessage(view: TextView) {
        view.visibility = View.GONE
    }

    private fun showErrorMessage(message: String, view: TextView) {
        view.visibility = View.VISIBLE
        view.text = message
    }

    private fun validateBPValues() {
        addNewBPModel?.let {
            val validationBPResultModel = Validator.checkValidBPInput(this.requireContext(), it)
            if (validationBPResultModel.status) {
                hideErrorMessage(BPNewReadingBinding.tvErrorMessage)
                val map = HashMap<String, Any>()
                map[DefinedParams.BPLog_Details] = it
                CommonUtils.calculateAverageBloodPressure(requireContext(), map)
                BPList.add(BPResponse(DateUtils.getTodayDate_DDMMYYYY(),
                    "${map[DefinedParams.Avg_Systolic]} / ${map[DefinedParams.Avg_Diastolic]}",
                    map[DefinedParams.Avg_Pulse].toString())
                )
                hideShowBPView(true)
                binding.rvBPList.adapter?.notifyDataSetChanged()
            } else {
                showErrorMessage(
                    validationBPResultModel.message ?: getString(R.string.default_user_input_error),
                    BPNewReadingBinding.tvErrorMessage
                )
            }
        } ?: kotlin.run {
            showErrorMessage(
                getString(R.string.default_user_input_error),
                BPNewReadingBinding.tvErrorMessage
            )
        }
    }
}