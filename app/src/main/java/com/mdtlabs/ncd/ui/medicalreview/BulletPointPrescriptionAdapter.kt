package com.mdtlabs.ncd.ui.medicalreview

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.data.model.PatientPrescription
import com.mdtlabs.ncd.databinding.RowBulletPointsBinding

class BulletPointPrescriptionAdapter(
    private val list: ArrayList<PatientPrescription>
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

        val prescriptionDetail = StringBuffer()
        prescriptionDetail.append(model.medication_name)
        prescriptionDetail.append(holder.context.getString(R.string.hypen_symbol_space))
        with(model){
            if(form.isNotEmpty()){
                prescriptionDetail.append(form)
                prescriptionDetail.append(holder.context.getString(R.string.forward_slash))
            }
            if(dosage.isNotEmpty() && unit.isNotEmpty()){
                val dosagePrescribed = "$dosage $unit"
                prescriptionDetail.append(dosagePrescribed)
                prescriptionDetail.append(holder.context.getString(R.string.forward_slash))
            }
            if(frequency.isNotEmpty()){
                prescriptionDetail.append(frequency)
                prescriptionDetail.append(holder.context.getString(R.string.forward_slash))
            }
            if(days_prescribed.toString().isNotEmpty()){
                val days = "$days_prescribed days"
                prescriptionDetail.append(days)
                prescriptionDetail.append(holder.context.getString(R.string.forward_slash))
            }
            if(instruction.isNotEmpty()){
                prescriptionDetail.append(instruction)
            }
        }
        holder.binding.tvTitle.text = prescriptionDetail
    }

    override fun getItemCount(): Int {
        return list.size
    }
}