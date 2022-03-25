package com.mdtlabs.ncd.ui.medicalreview

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.data.model.LabTestHistory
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
        holder.binding.tvTitle.text = model.medication_name
    }

    override fun getItemCount(): Int {
        return list.size
    }
}