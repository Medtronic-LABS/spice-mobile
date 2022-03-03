package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.databinding.RowBloodPressureBinding
import com.mdtlabs.ncd.ui.medicalreview.model.BPResponse

class BPAdapter(
        private val BPList: List<BPResponse>
    ) : RecyclerView.Adapter<BPAdapter.BPHolder>()  {

    class BPHolder(val binding: RowBloodPressureBinding) : RecyclerView.ViewHolder(binding.root) {
        val viewContext: Context = binding.root.context
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BPHolder {
        return BPHolder(
            RowBloodPressureBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: BPHolder, position: Int) {
        val bpModel = BPList[position]
        holder.binding.tvAssessmentDate.text = bpModel.assessmentDate
        holder.binding.tvAverageBP.text = bpModel.averageBP
        holder.binding.tvPulse.text = bpModel.pulse ?: ""
    }

    override fun getItemCount(): Int {
        return BPList.size
    }
}