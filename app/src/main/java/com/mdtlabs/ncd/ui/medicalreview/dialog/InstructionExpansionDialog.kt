package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.data.model.PrescriptionModel
import com.mdtlabs.ncd.databinding.DialogInstructionExpansionBinding
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PrescriptionCopyViewModel

class InstructionExpansionDialog(val model: PrescriptionModel) : DialogFragment(),
    View.OnClickListener {

    private val prescriptionViewModel: PrescriptionCopyViewModel by activityViewModels()


    companion object {
        const val TAG = "InstructionExpansionDialog"
        fun newInstance(model: PrescriptionModel): InstructionExpansionDialog {
            return InstructionExpansionDialog(model)
        }
    }

    private lateinit var binding: DialogInstructionExpansionBinding


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogInstructionExpansionBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        dialog?.window?.attributes?.windowAnimations = R.style.dialogEnterExitAnimation
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
    }

    private fun initView() {
        binding.btnDone.setOnClickListener(this)
        binding.ivClose.setOnClickListener(this)
        binding.etInstruction.setText(model.instruction_note)
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.btnDone.id -> {
                val instructionText = binding.etInstruction.text
                if (!instructionText.isNullOrEmpty()) {
                    binding.tvErrorMessage.visibility = View.GONE
                    model.instruction_note = instructionText.toString()
                    model.isInstructionUpdated = true
                    prescriptionViewModel.reloadInstruction.value = true
                    dismiss()
                } else {
                    model.isInstructionUpdated = false
                    binding.tvErrorMessage.visibility = View.VISIBLE
                }
            }
            binding.ivClose.id -> {
                dismiss()
            }
        }
    }


}