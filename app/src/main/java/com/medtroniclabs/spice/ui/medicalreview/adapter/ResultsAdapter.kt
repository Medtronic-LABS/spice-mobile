package com.medtroniclabs.spice.ui.medicalreview.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.databinding.SummaryLayoutBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams

class ResultsAdapter(private var dataList: ArrayList<Map<String, Any>>) : RecyclerView.Adapter<ResultsAdapter.ViewHolder>() {

    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            SummaryLayoutBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }
    class ViewHolder(val binding: SummaryLayoutBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(position: Int, item: Map<String, Any>) {

            if(item.containsKey(DefinedParams.Result_Name)) {
                binding.tvKey.text = item[DefinedParams.Result_Name] as String? ?: "-"
            }
            val strBuilder = StringBuilder()
            if(item.containsKey(DefinedParams.Result_Value)) {
                strBuilder.append(item[DefinedParams.Result_Value] as String? ?: "")
            }
            strBuilder.append(" ")
            if(item.containsKey(DefinedParams.Unit)) {
                strBuilder.append(item[DefinedParams.Unit] as String? ?: "")
            }
            binding.tvRowSeparator.text = ":"
            binding.tvValue.text = strBuilder.toString()
        }
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        dataList.let {
            holder.bind(position, it[position])
        }
    }

    override fun getItemCount(): Int = dataList.size
}