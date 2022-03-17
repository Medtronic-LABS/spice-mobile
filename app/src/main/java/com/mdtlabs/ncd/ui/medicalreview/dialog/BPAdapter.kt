package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.databinding.RowBloodPressureBinding
import com.mdtlabs.ncd.data.model.BPResponse
import java.text.DecimalFormat

class BPAdapter(
    private val BPList: ArrayList<BPResponse>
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
        holder.binding.tvAssessmentDate.text = DateUtils.convertDateTimeToDate(bpModel.created_at,
            DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ, DateUtils.DATE_FORMAT_ddMMMyyyy
        )
        val df = DecimalFormat("###.#")
        holder.binding.tvAverageBP.text = "${df.format(bpModel.avg_systolic)}/${df.format(bpModel.avg_diastolic)}"
        holder.binding.tvPulse.text =  "-"
        bpModel.avg_pulse?.let {
            holder.binding.tvPulse.text = it.toString()
        }
    }

    override fun getItemCount(): Int {
        return BPList.size
    }
}