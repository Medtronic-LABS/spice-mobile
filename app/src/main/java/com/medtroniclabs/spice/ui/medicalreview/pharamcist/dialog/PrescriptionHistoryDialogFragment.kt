package com.medtroniclabs.spice.ui.medicalreview.pharamcist.dialog

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.data.model.PrescriptionRefillHistoryResponse
import com.medtroniclabs.spice.databinding.FragmentDialogPrescriptionHistoryBinding

class PrescriptionHistoryDialogFragment (private val prescriptionLists: ArrayList<PrescriptionRefillHistoryResponse>) :
    DialogFragment(),
    View.OnClickListener{

        private lateinit var binding: FragmentDialogPrescriptionHistoryBinding
        private lateinit var prescriptionHistoryAdapter : PrescriptionHistoryAdapter

        companion object{
            const val TAG = "PrescriptionSignatureDialogFragment"
            fun newInstance(prescriptionLists: ArrayList<PrescriptionRefillHistoryResponse>): PrescriptionHistoryDialogFragment {
                return PrescriptionHistoryDialogFragment(prescriptionLists)
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentDialogPrescriptionHistoryBinding.inflate(inflater,container,false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
        setListeners()
    }

    private fun setListeners() {
        binding.clTitleCard.ivClose.safeClickListener(this)
        binding.btnClose.safeClickListener(this)
    }

    private fun initializeView() {
        isCancelable = false

        if(prescriptionLists.size > 0)
        {
            prescriptionHistoryAdapter = PrescriptionHistoryAdapter(prescriptionLists)
            binding.rvMedicationHistory.layoutManager = LinearLayoutManager(requireContext())
            binding.rvMedicationHistory.adapter = prescriptionHistoryAdapter
            binding.tvNoRecord.visibility = View.GONE
            binding.rvMedicationHistory.visibility = View.VISIBLE
        }else{
            binding.tvNoRecord.visibility = View.VISIBLE
            binding.rvMedicationHistory.visibility = View.GONE
        }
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
            binding.clTitleCard.ivClose.id -> dismiss()
            binding.btnClose.id -> dismiss()
        }
    }
}