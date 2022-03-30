package com.mdtlabs.ncd.ui.medicalreview

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.data.model.PatientPrescription
import com.mdtlabs.ncd.databinding.AdapterMedicationHistoryBinding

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
                    prescribed_since.let { prescribedSince ->
                        tvPrescribedDate.text = DateUtils.convertDateTimeToDate(
                            getTime(prescribedSince),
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