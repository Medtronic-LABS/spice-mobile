package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.data.model.BloodGlucose
import com.mdtlabs.ncd.databinding.RowBloodGlucoseBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams

class BloodGlucoseAdapter(
    private val context: Context,
    private val bloodGlucoseList: ArrayList<BloodGlucose>
    ): RecyclerView.Adapter<BloodGlucoseAdapter.BloodGlucoseHolder>() {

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
        holder.binding.tvNoRecord.visibility = View.GONE
        if (bloodGlucoseList.isNullOrEmpty()) {
            holder.binding.tvNoRecord.visibility = View.VISIBLE
            holder.binding.tvNoRecord.text = context.getString(R.string.no_record_blood_glucose)
        } else {
            val model = bloodGlucoseList[position]
            holder.binding.tvAssessmentDate.text = DateUtils.convertDateTimeToDate(model.created_at,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ, DateUtils.DATE_FORMAT_ddMMMyyyy
            )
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
    }

    override fun getItemCount(): Int {
        return if (bloodGlucoseList.isNullOrEmpty()) {
            1
        } else {
            bloodGlucoseList.size
        }
    }
}