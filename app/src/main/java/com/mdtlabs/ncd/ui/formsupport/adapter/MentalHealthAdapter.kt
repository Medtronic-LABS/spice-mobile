package com.mdtlabs.ncd.ui.formsupport.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.databinding.RowMentalHealthBinding

class MentalHealthAdapter: RecyclerView.Adapter<MentalHealthAdapter.MentalHealthViewHolder>() {

    class MentalHealthViewHolder(val binding:RowMentalHealthBinding):RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MentalHealthViewHolder {
        return MentalHealthViewHolder(RowMentalHealthBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        ))
    }

    override fun onBindViewHolder(holder: MentalHealthViewHolder, position: Int) {

    }

    override fun getItemCount(): Int {

         return 0
    }

}