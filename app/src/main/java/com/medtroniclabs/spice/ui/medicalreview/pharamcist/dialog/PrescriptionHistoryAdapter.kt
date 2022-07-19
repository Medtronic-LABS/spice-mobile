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
                    tvMedicationName.text = if(medication_name.isNullOrEmpty()) context.getString(R.string.separator_hyphen) else medication_name
                    tvDosage.text = if(dosage_unit_value.isNullOrEmpty()) context.getString(R.string.separator_hyphen) else dosage_unit_value
                    tvUnit.text = if(dosage_unit_name.isNullOrEmpty()) context.getString(R.string.separator_hyphen) else dosage_unit_name
                    tvForm.text = if(dosage_form_name.isNullOrEmpty()) context.getString(R.string.separator_hyphen) else dosage_form_name
                    tvFrequency.text = if(dosage_frequency_name.isNullOrEmpty()) context.getString(R.string.separator_hyphen) else dosage_frequency_name
                    tvPrescribedDays.text = if (prescribed_days?.toString().isNullOrEmpty()) context.getString(R.string.separator_hyphen) else prescribed_days.toString()
                    tvFilledDays.text = if (prescription_filled_days?.toString().isNullOrEmpty()) context.getString(R.string.separator_hyphen) else prescription_filled_days.toString()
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