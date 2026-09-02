package org.medtroniclabs.uhis.ui.pharmacist.fragment

import android.R
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.recyclerview.widget.LinearLayoutManager
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.data.DispensePrescriptionResponse
import org.medtroniclabs.uhis.databinding.NcdPrescriptionHistoryDialogFragmentBinding
import org.medtroniclabs.uhis.formgeneration.extension.parcelableArrayList
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.ui.BaseDialogFragment
import org.medtroniclabs.uhis.ui.pharmacist.adapter.NCDPrescriptionHistoryAdapter

class NCDPrescriptionHistoryDialogFragment :
    BaseDialogFragment(),
    View.OnClickListener {
    private var binding by viewBinding<NcdPrescriptionHistoryDialogFragmentBinding>()
    private lateinit var prescriptionHistoryAdapter: NCDPrescriptionHistoryAdapter
    private lateinit var prescriptionLists: ArrayList<DispensePrescriptionResponse>

    companion object {
        const val TAG = "PrescriptionSignatureDialogFragment"
        const val PRESCRIPTION_LIST = "PRESCRIPTION_LIST"

        fun newInstance(prescriptionList: ArrayList<DispensePrescriptionResponse>): NCDPrescriptionHistoryDialogFragment {
            val args = Bundle().apply {
                putParcelableArrayList(PRESCRIPTION_LIST, prescriptionList)
            }
            return NCDPrescriptionHistoryDialogFragment().apply {
                arguments = args
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        binding = NcdPrescriptionHistoryDialogFragmentBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        readArguments()
        initializeView()
        setListeners()
    }

    private fun readArguments() {
        arguments?.parcelableArrayList<DispensePrescriptionResponse>(PRESCRIPTION_LIST)?.let {
            prescriptionLists = it
        }
    }

    private fun setListeners() {
        binding.ivClose.safeClickListener(this)
        binding.btnClose.safeClickListener(this)
    }

    private fun initializeView() {
        isCancelable = false

        if (prescriptionLists.size > 0) {
            prescriptionHistoryAdapter = NCDPrescriptionHistoryAdapter(prescriptionLists)
            binding.rvMedicationHistory.layoutManager = LinearLayoutManager(requireContext())
            binding.rvMedicationHistory.adapter = prescriptionHistoryAdapter
            binding.tvNoRecord.gone()
            binding.rvMedicationHistory.visible()
        } else {
            binding.tvNoRecord.visible()
            binding.rvMedicationHistory.gone()
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
        )
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.ivClose.id -> dismiss()
            binding.btnClose.id -> dismiss()
        }
    }

    override fun getUserJourney(): String = AnalyticsDefinedParams.PRESCRIPTION_HISTORY_DIALOG
}
