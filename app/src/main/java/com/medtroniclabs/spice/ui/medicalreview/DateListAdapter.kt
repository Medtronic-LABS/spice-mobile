package com.medtroniclabs.spice.ui.medicalreview

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.data.model.VisitDateModel
import com.medtroniclabs.spice.databinding.LayoutDateListAdapterBinding

class DateListAdapter(
    val list: ArrayList<VisitDateModel>,
    var selectedPatientId: String?,
    val listener: DateSelectionListener
) :
    RecyclerView.Adapter<DateListAdapter.DateViewHolder>() {
    class DateViewHolder(val binding: LayoutDateListAdapterBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DateViewHolder {
        return DateViewHolder(
            LayoutDateListAdapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: DateViewHolder, position: Int) {
        val model = list[position]
        holder.binding.tvDate.text = DateUtils.convertDateTimeToDate(
            model.visit_date,
            DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
            DateUtils.DATE_FORMAT_ddMMMyyyy
        )
        if (selectedPatientId == model._id) {
            holder.binding.ivSelected.visibility = View.VISIBLE
        } else {
            holder.binding.ivSelected.visibility = View.GONE
        }
        holder.binding.root.safeClickListener {
            listener.onDateSelected(model._id)
        }
    }

    override fun getItemCount(): Int {
        return list.size
    }

}