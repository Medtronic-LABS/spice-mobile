package com.medtroniclabs.spice.ui.medicalreview

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.data.model.PatientPrescription
import com.medtroniclabs.spice.data.model.SummaryPrescription
import com.medtroniclabs.spice.databinding.RowBulletPointsBinding

class BulletPointPrescriptionAdapter(
    private val list: List<Any>
) : RecyclerView.Adapter<BulletPointPrescriptionAdapter.BulletPointViewHolder>() {

    class BulletPointViewHolder(val binding: RowBulletPointsBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val context: Context = binding.root.context
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BulletPointViewHolder {
        return BulletPointViewHolder(
            RowBulletPointsBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: BulletPointViewHolder, position: Int) {
        val model = list[position]
        val pos = position + 1
        val slNo = "$pos."
        holder.binding.tvBullet.text = slNo
        holder.binding.tvTitle.text = getDisplayStringFrom(model, holder)
    }

    private fun getDisplayStringFrom(model: Any, holder: BulletPointViewHolder): StringBuffer {
        val prescriptionDetail = StringBuffer()
        if (model is PatientPrescription) {
            prescriptionDetail.append(model.medication_name)
            prescriptionDetail.append(holder.context.getString(R.string.separator_hyphen_space))
            with(model) {
                if (form != null && form.isNotEmpty()) {
                    prescriptionDetail.append(form)
                }
                if (dosage != null && dosage.isNotEmpty() && unit != null && unit.isNotEmpty()) {
                    val dosagePrescribed = "$dosage $unit"
                    prescriptionDetail.append(holder.context.getString(R.string.forward_slash))
                    prescriptionDetail.append(dosagePrescribed)

                }
                if (frequency != null && frequency.isNotEmpty()) {
                    prescriptionDetail.append(holder.context.getString(R.string.forward_slash))
                    prescriptionDetail.append(frequency)
                }
                if (days_prescribed != null && days_prescribed.toString().isNotEmpty()) {
                    prescriptionDetail.append(holder.context.getString(R.string.forward_slash))
                    val days = "$days_prescribed days"
                    prescriptionDetail.append(days)
                }
                if (instruction != null && instruction.isNotEmpty()) {
                    prescriptionDetail.append(holder.context.getString(R.string.forward_slash))
                    prescriptionDetail.append(instruction)
                }
            }
        } else if (model is SummaryPrescription) {
            prescriptionDetail.append(model.medication_name)
            prescriptionDetail.append(holder.context.getString(R.string.separator_hyphen_space))
            with(model) {
                if (dosage_form_name.isNotEmpty()) {
                    prescriptionDetail.append(dosage_form_name)
                }
                if (dosage_unit_value.isNotEmpty() && dosage_unit_name.isNotEmpty()) {

                    prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                    val dosagePrescribed = "$dosage_unit_value $dosage_unit_name"
                    prescriptionDetail.append(dosagePrescribed)
                }
                if (dosage_frequency_name.isNotEmpty()) {

                    prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                    prescriptionDetail.append(dosage_frequency_name)
                }
                if (prescribed_days.toString().isNotEmpty()) {
                    val days = "$prescribed_days days"
                    prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                    prescriptionDetail.append(days)
                }
                if (instruction_note.isNotEmpty()) {
                    prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                    prescriptionDetail.append(instruction_note)
                }
            }
        }
        return prescriptionDetail
    }

    override fun getItemCount(): Int {
        return list.size
    }
}