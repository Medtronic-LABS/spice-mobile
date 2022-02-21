package com.mdtlabs.ncd.ui

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.FragmentConfirmDiagnosisBinding

class ConfirmDiagnosisFragment : DialogFragment(),
    View.OnClickListener {

    lateinit var binding: FragmentConfirmDiagnosisBinding

    companion object {
        const val TAG = "ConfirmDiagnosis"
        fun newInstance(): ConfirmDiagnosisFragment {
            return ConfirmDiagnosisFragment()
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
        binding = FragmentConfirmDiagnosisBinding.inflate(inflater, container, false)

        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnClose.setOnClickListener(this)
        setAdapterViews()
    }

    override fun onStart() {
        super.onStart()
        val window = dialog?.window
        window?.setLayout(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        val params: WindowManager.LayoutParams? = window?.attributes
        params?.width = 2000
        window?.attributes = params
    }

    private fun setAdapterViews() {

        val diagnosisList = arrayListOf(
            "HyperTension",
            "Diabetes Mellitus Type 2",
            "Diabetes Mellitus Type 1",
            "Gestational Diabetes Mellitus",
            "Eclampsia",
            "Pre-Eclampsia",
            "Anxiety",
            "Depression"
        )

        val layoutManager = FlexboxLayoutManager(requireContext())
        layoutManager.flexDirection = FlexDirection.ROW
        layoutManager.justifyContent = JustifyContent.FLEX_START
        binding.rvDiagnosis.layoutManager = layoutManager
        binding.rvDiagnosis.adapter = DiagnosisAdapter(diagnosisList) { selectedDiagnosisList ->
            enableConfirm(!selectedDiagnosisList.isNullOrEmpty())
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnClose -> {
                this.dismiss()
            }
            R.id.btnCancel -> {
                this.dismiss()
            }
            R.id.btnConfirm -> {
                this.dismiss()
            }
        }
    }

    private fun enableConfirm(isEnabled: Boolean) {
        binding.btnConfirm.isEnabled = isEnabled
    }

}