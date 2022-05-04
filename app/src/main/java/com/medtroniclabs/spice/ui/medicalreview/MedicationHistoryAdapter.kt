package com.medtroniclabs.spice.ui.medicalreview

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.data.model.PatientPrescription
import com.medtroniclabs.spice.databinding.AdapterMedicationHistoryBinding

class MedicationHistoryAdapter(
    private val medicationLists: ArrayList<PatientPrescription>
) :
    RecyclerView.Adapter<MedicationHistoryAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: AdapterMedicationHistoryBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {

        override fun onClick(mView: View?) {
            when (mView) {
                binding.root -> {
                }
            }
        }

        fun bind(position: Int, item: PatientPrescription) {
            binding.apply {
                with(item) {
                    prescribed_at.let { prescribed_at ->
                        tvPrescribedDate.text = DateUtils.convertDateTimeToDate(
                            getTime(prescribed_at),
                            DateUtils.DATE_FORMAT_yyyyMMddHHmmss,
                            DateUtils.DATE_FORMAT_ddMMMyyyy
                        )
                    }
                    tvDosage.text = dosage
                    tvUnit.text = getDosageUnit(unit ?: "")
                    tvForm.text = form
                    tvFrequency.text = frequency
                    tvPrescribedDays.text = days_prescribed.toString()
                    tvInformation.text = instruction
                }
            }
        }
    }

    private fun getTime(dateFormat: String): String {
        return dateFormat.split("+")[0]
    }

    private fun getDosageUnit(dosageUnit: String): String {
        val dosage: String
        val str = dosageUnit.split(" ")
        dosage = str[0].trim()
        return dosage
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            AdapterMedicationHistoryBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        medicationLists.let {
            holder.bind(position, it[position])
        }
    }

    override fun getItemCount(): Int = medicationLists.size
}