package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.databinding.RowBloodGlucoseBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.medicalreview.model.BloodGlucose

class BloodGlucoseAdapter(private val bloodGlucoseList: List<BloodGlucose>): RecyclerView.Adapter<BloodGlucoseAdapter.BloodGlucoseHolder>() {

    class BloodGlucoseHolder(val binding: RowBloodGlucoseBinding) : RecyclerView.ViewHolder(binding.root) {
        val viewContext: Context = binding.root.context
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BloodGlucoseHolder {
        return BloodGlucoseHolder(
            RowBloodGlucoseBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: BloodGlucoseHolder, position: Int) {
        val model = bloodGlucoseList[position]
        holder.binding.tvAssessmentDate.text = DateUtils.getTodayDate_DDMMYYYY()
        holder.binding.tvRandomBloodSugar.text = "-"
        holder.binding.tvFastingBloodSugar.text = "-"
        holder.binding.tvHbA1c.text = "-"
        model.glucose_type?.let { glucoseType ->
            if (glucoseType == DefinedParams.RBS) {
                holder.binding.tvRandomBloodSugar.text = model.glucose_value
            } else {
                holder.binding.tvFastingBloodSugar.text = model.glucose_value
            }
        }
        model.hba1c?.let {
            holder.binding.tvHbA1c.text = it
        }
    }

    override fun getItemCount(): Int {
        return bloodGlucoseList.size
    }
}