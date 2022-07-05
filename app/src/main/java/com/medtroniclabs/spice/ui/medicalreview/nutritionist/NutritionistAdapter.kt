package com.medtroniclabs.spice.ui.medicalreview.nutritionist

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.appextensions.markMandatory
import com.medtroniclabs.spice.data.model.NutritionistListResponse
import com.medtroniclabs.spice.databinding.LayoutNutritionistAdapterBinding

class NutritionistAdapter(val list: ArrayList<NutritionistListResponse>) :
    RecyclerView.Adapter<NutritionistAdapter.NutritionistViewHolder>() {

    inner class NutritionistViewHolder(val binding: LayoutNutritionistAdapterBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(pos: Int, model: NutritionistListResponse) {
            binding.tvLifestyleAssessmentLbl.markMandatory()
            binding.tvOtherNotesLbl.markMandatory()
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): NutritionistViewHolder {
        return NutritionistViewHolder(
            LayoutNutritionistAdapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: NutritionistViewHolder, position: Int) {
        list.let {
            holder.bind(position, it[position])
        }
    }

    override fun getItemCount(): Int {
        return list.size
    }
}