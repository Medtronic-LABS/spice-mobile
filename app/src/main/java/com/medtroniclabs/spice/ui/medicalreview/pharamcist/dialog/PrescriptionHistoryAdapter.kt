package com.medtroniclabs.spice.ui.medicalreview.pharamcist.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.data.model.PrescriptionRefillHistoryResponse
import com.medtroniclabs.spice.databinding.AdapterPrescriptionHistoryBinding

class PrescriptionHistoryAdapter(
    private val prescriptionList: ArrayList<PrescriptionRefillHistoryResponse>
) :
    RecyclerView.Adapter<PrescriptionHistoryAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: AdapterPrescriptionHistoryBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {
        val context: Context = binding.root.context
        override fun onClick(mView: View?) {
            when (mView) {
                binding.root -> {
                }
            }
        }

        fun bind(position: Int, item: PrescriptionRefillHistoryResponse) {
            binding.apply {
                with(item) {
                    tvMedicationName.text = if(medicationName.isNullOrBlank()) context.getString(R.string.separator_hyphen) else medicationName
                    tvDosage.text = if(dosageUnitValue.isNullOrBlank()) context.getString(R.string.separator_hyphen) else dosageUnitValue
                    tvUnit.text = if(dosageUnitName.isNullOrBlank()) context.getString(R.string.separator_hyphen) else dosageUnitName
                    tvForm.text = if(dosageFormName.isNullOrBlank()) context.getString(R.string.separator_hyphen) else dosageFormName
                    tvFrequency.text = if(dosageFrequencyName.isNullOrBlank()) context.getString(R.string.separator_hyphen) else dosageFrequencyName
                    tvPrescribedDays.text = if (prescribedDays?.toString().isNullOrBlank()) context.getString(R.string.separator_hyphen) else prescribedDays.toString()
                    tvFilledDays.text = if (prescriptionFilledDays?.toString().isNullOrBlank()) context.getString(R.string.separator_hyphen) else prescriptionFilledDays.toString()
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PrescriptionHistoryAdapter.ViewHolder {
        return ViewHolder(
            AdapterPrescriptionHistoryBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: PrescriptionHistoryAdapter.ViewHolder, position: Int) {
        prescriptionList.let {
            holder.bind(position, it[position])
        }
    }

    override fun getItemCount(): Int = prescriptionList.size
}