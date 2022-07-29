package com.medtroniclabs.spice.ui.medicalreview

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.data.model.PrescriptionModel
import com.medtroniclabs.spice.databinding.DiscontinedMedicationListAdapterBinding

class DiscontinuedMedicationAdapter(
    private val medicationLists: ArrayList<PrescriptionModel>,
    private val medicationListener: MedicationListener
) :
    RecyclerView.Adapter<DiscontinuedMedicationAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: DiscontinedMedicationListAdapterBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {

        override fun onClick(mView: View?) {
            when (mView) {
                binding.root -> {
                }
                binding.tvDaysPrescribed -> {
                    medicationListener.openMedicalHistory(medicationLists[layoutPosition]._id ?: "")
                }
            }
        }

        fun bind(position: Int, item: PrescriptionModel) {
            binding.apply {
                binding.tvDaysPrescribed.paintFlags = Paint.UNDERLINE_TEXT_FLAG
                with(item) {
                    tvDMMedicationName.text = medication_name
                    tvDMDosage.text = dosage_unit_value
                    tvDMUnit.text = getDosageUnit(dosage_unit_name ?: "")
                    tvDMForm.text = dosage_form_name
                    tvDMFrequency.text = dosage_frequency_name
                    prescribed_since?.let { prescribedSince ->
                        tvStartedFrom.text = DateUtils.convertDateTimeToDate(
                            getTime(prescribedSince),
                            DateUtils.DATE_FORMAT_yyyyMMddHHmmss,
                            DateUtils.DATE_FORMAT_ddMMMyyyy
                        )
                    }
                    discontinued_on?.let { discontinuedOn ->
                        tvDiscontinuedOn.text = DateUtils.convertDateTimeToDate(
                            getTime(discontinuedOn),
                            DateUtils.DATE_FORMAT_yyyyMMddHHmmss,
                            DateUtils.DATE_FORMAT_ddMMMyyyy
                        )
                    }
                    tvDaysPrescribed.text = prescribed_days.toString()
                }

                tvDaysPrescribed.safeClickListener(this@ViewHolder)
            }
        }

        private fun getDosageUnit(dosageUnit: String): String {
            val dosage: String
            val str = dosageUnit.split(" ")
            dosage = str[0].trim()
            return dosage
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
            DiscontinedMedicationListAdapterBinding.inflate(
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