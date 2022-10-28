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
            prescriptionDetail.append(model.medicationName)
            prescriptionDetail.append(holder.context.getString(R.string.separator_hyphen_space))
            patientPrescription(model, prescriptionDetail, holder)
        } else if (model is SummaryPrescription) {
            prescriptionDetail.append(model.medicationName)
            prescriptionDetail.append(holder.context.getString(R.string.separator_hyphen_space))
            summaryPrescription(model, prescriptionDetail, holder)
        }
        return prescriptionDetail
    }

    private fun summaryPrescription(
        model: SummaryPrescription,
        prescriptionDetail: StringBuffer,
        holder: BulletPointViewHolder
    ) {
        with(model) {
            if (dosageFormName.isNotEmpty()) {
                prescriptionDetail.append(dosageFormName)
            }
            if (dosageUnitValue.isNotEmpty() && dosageUnitName.isNotEmpty()) {

                prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                val dosagePrescribed = "$dosageUnitValue $dosageUnitName"
                prescriptionDetail.append(dosagePrescribed)
            }
            if (dosageFrequencyName.isNotEmpty()) {
                prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                prescriptionDetail.append(dosageFrequencyName)
            }
            if (prescribedDays.toString().isNotEmpty()) {
                val days = "$prescribedDays days"
                prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                prescriptionDetail.append(days)
            }
            if (instructionNote.isNotEmpty()) {
                prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                prescriptionDetail.append(instructionNote)
            }
        }
    }

    private fun patientPrescription(
        model: PatientPrescription,
        prescriptionDetail: StringBuffer,
        holder: BulletPointViewHolder
    ) {
        with(model) {
            if (form != null && form.isNotEmpty()) {
                prescriptionDetail.append(form)
            }
            if (dosage != null && dosage.isNotEmpty() && unit != null && unit.isNotEmpty()) {
                val dosagePrescribed = "$dosage $unit"
                prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                prescriptionDetail.append(dosagePrescribed)

            }
            if (frequency != null && frequency.isNotEmpty()) {
                prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                prescriptionDetail.append(frequency)
            }
            if (daysPrescribed != null && daysPrescribed.toString().isNotEmpty()) {
                prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                val days = "$daysPrescribed days"
                prescriptionDetail.append(days)
            }
            if (instruction != null && instruction.isNotEmpty()) {
                prescriptionDetail.append(holder.context.getString(com.medtroniclabs.spice.R.string.forward_slash))
                prescriptionDetail.append(instruction)
            }
        }
    }

    override fun getItemCount(): Int {
        return list.size
    }
}