package com.mdtlabs.ncd.ui.assessment

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.dp
import com.mdtlabs.ncd.appextensions.textSizeSsp
import com.mdtlabs.ncd.databinding.LayoutChooseComplianceBinding
import com.mdtlabs.ncd.db.tables.MedicalComplianceEntity
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams

class ComplianceChooseDialog: DialogFragment(), View.OnClickListener {

    lateinit var binding: LayoutChooseComplianceBinding

    private val viewModel: AssessmentViewModel by activityViewModels()

    private var selectedModel: MedicalComplianceEntity? = null

    companion object {
        const val TAG = "ComplianceChooseDialog"
        fun newInstance(): ComplianceChooseDialog {
            return ComplianceChooseDialog()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = LayoutChooseComplianceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView(view)
        viewModel.getMedicationParentComplianceList()
        attachObserver()
    }

    private fun initializeView(view: View) {
        binding.compliance.rgGroup.orientation = RadioGroup.VERTICAL
        binding.btnCancel.setOnClickListener(this)
        binding.btnOkay.setOnClickListener(this)
    }

    private fun attachObserver() {
        viewModel.medicationParentComplianceResponse.observe(viewLifecycleOwner) { list ->
            loadRadioButtons(list, binding.compliance.rgGroup)
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
    }

    override fun onClick(view: View?) {
        when (view?.id) {

            R.id.btnCancel -> {
                dismiss()
            }

            R.id.btnOkay -> {
                selectedModel?.let { entity ->
                    viewModel.selectedMedication?.postValue(entity)
                }
                dismiss()
            }
        }
    }

    private fun loadRadioButtons(
        list: List<MedicalComplianceEntity>,
        complianceRadioGroup: RadioGroup
    ) {
        complianceRadioGroup.removeAllViews()
        list.forEachIndexed { index, model ->
            val radioButton = RadioButton(complianceRadioGroup.context)
            radioButton.id = index
            radioButton.tag = model._id
            radioButton.setPadding(20.dp, 0, 20.dp, 0)
            val colorStateList = ColorStateList(
                arrayOf(
                    intArrayOf(-android.R.attr.state_checked),
                    intArrayOf(android.R.attr.state_checked)
                ), intArrayOf(
                    ContextCompat.getColor(
                        complianceRadioGroup.context,
                        R.color.purple
                    ),  // disabled
                    ContextCompat.getColor(complianceRadioGroup.context, R.color.purple) // enabled
                )
            )
            viewModel.selectedMedication.value?.let { selected ->
                if (selected._id == model._id) {
                    radioButton.isChecked = true
                }
            }

            radioButton.buttonTintList = colorStateList
            radioButton.invalidate()
            radioButton.textSizeSsp = DefinedParams.SSP16
            radioButton.text = model.name
            radioButton.layoutParams = RadioGroup.LayoutParams(
                RadioGroup.LayoutParams.WRAP_CONTENT,
                RadioGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
            radioButton.setTextColor(
                ContextCompat.getColor(
                    complianceRadioGroup.context,
                    R.color.navy_blue
                )
            )
            radioButton.typeface =
                ResourcesCompat.getFont(complianceRadioGroup.context, R.font.inter_regular)
            complianceRadioGroup.addView(radioButton)

            complianceRadioGroup.setOnCheckedChangeListener { radioGroup, id ->
                selectedModel = list[id]
            }
        }
    }
}