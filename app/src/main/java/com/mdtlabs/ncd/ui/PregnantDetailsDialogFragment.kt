package com.mdtlabs.ncd.ui

import android.os.Bundle
import android.view.*
import android.widget.RadioGroup
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.DialogFragment
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.FragmentPregnantDetailsDialogBinding

class PregnantDetailsDialogFragment : DialogFragment(), RadioGroup.OnCheckedChangeListener,
    View.OnClickListener {
    lateinit var binding: FragmentPregnantDetailsDialogBinding

    companion object {
        const val TAG = "PregnantDetails"
        fun newInstance(): PregnantDetailsDialogFragment {
            return PregnantDetailsDialogFragment()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentPregnantDetailsDialogBinding.inflate(inflater, container, false)

        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rgDiagnosis?.setOnCheckedChangeListener(this)
        binding.rgDiagnosisOne?.setOnCheckedChangeListener(this)
        binding.rgDiagnosisTwo?.setOnCheckedChangeListener(this)
        binding.btnClose.setOnClickListener(this)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private var isRadioButtonChecked = true
    override fun onCheckedChanged(radioGroup: RadioGroup?, radioButton: Int) {
        if (radioButton != -1 && isRadioButtonChecked) {
            isRadioButtonChecked = false
            if (radioButton == R.id.rbNone || radioButton == R.id.rbEclampsia || radioButton == R.id.rbPreEclampsia) {
                binding.rgDiagnosisTwo?.clearCheck()
            } else if (radioButton == R.id.rbGestationalDiabetes) {
                binding.rgDiagnosisOne?.clearCheck()
            }
        }
        isRadioButtonChecked = true
        when (radioGroup?.id) {
            R.id.rgDiagnosisOne -> {
                when (radioButton) {
                    R.id.rbNone -> {
                        changeRadioGroupTypeFace(R.id.rbNone)
                        showDiagnosisDetails(false)
                    }
                    R.id.rbEclampsia -> {
                        changeRadioGroupTypeFace(R.id.rbEclampsia)
                        showDiagnosisDetails(true)
                    }
                    R.id.rbPreEclampsia -> {
                        changeRadioGroupTypeFace(R.id.rbPreEclampsia)
                        showDiagnosisDetails(true)
                    }
                }
            }
            R.id.rgDiagnosisTwo -> {
                when (radioButton) {
                    R.id.rbGestationalDiabetes -> {
                        changeRadioGroupTypeFace(R.id.rbGestationalDiabetes)
                        showDiagnosisDetails(true)
                    }
                }
            }
            R.id.rgDiagnosis -> {
                when (radioButton) {
                    R.id.rbNone -> {
                        changeRadioGroupTypeFace(R.id.rbNone)
                        showDiagnosisDetails(false)
                    }
                    R.id.rbEclampsia -> {
                        changeRadioGroupTypeFace(R.id.rbEclampsia)
                        showDiagnosisDetails(true)
                    }
                    R.id.rbPreEclampsia -> {
                        changeRadioGroupTypeFace(R.id.rbPreEclampsia)
                        showDiagnosisDetails(true)
                    }
                    R.id.rbGestationalDiabetes -> {
                        changeRadioGroupTypeFace(R.id.rbGestationalDiabetes)
                        showDiagnosisDetails(true)
                    }
                }
            }
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnClose -> {
                this.dismiss()
            }
        }
    }

    private fun changeRadioGroupTypeFace(radioButtonId: Int) {
        when (radioButtonId) {
            R.id.rbNone -> {
                binding.rbEclampsia.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbPreEclampsia.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbGestationalDiabetes.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbNone.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
            }
            R.id.rbEclampsia -> {
                binding.rbNone.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbPreEclampsia.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbGestationalDiabetes.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbEclampsia.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
            }
            R.id.rbPreEclampsia -> {
                binding.rbNone.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbEclampsia.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbGestationalDiabetes.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbPreEclampsia.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
            }
            R.id.rbGestationalDiabetes -> {
                binding.rbNone.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbEclampsia.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbPreEclampsia.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
                binding.rbGestationalDiabetes.typeface =
                    ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
            }
        }
    }

    private fun showDiagnosisDetails(hasToBeShown: Boolean) {
        if (hasToBeShown) {
            binding.llPatientOnTreatment.visibility = View.VISIBLE
            binding.llTimeOfDiagnosis.visibility = View.VISIBLE
            binding.llGestationalAge.visibility = View.VISIBLE
        } else {
            binding.rgPatientOnTreatment.clearCheck()
            binding.llPatientOnTreatment.visibility = View.GONE
            binding.llTimeOfDiagnosis.visibility = View.GONE
            binding.llGestationalAge.visibility = View.GONE
        }
    }

}