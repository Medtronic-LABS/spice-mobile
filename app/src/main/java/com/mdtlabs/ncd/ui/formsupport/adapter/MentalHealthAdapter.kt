package com.mdtlabs.ncd.ui.formsupport.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.databinding.RowMentalHealthBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams

class MentalHealthAdapter(val list: ArrayList<Map<String, Any>>) :
    RecyclerView.Adapter<MentalHealthAdapter.MentalHealthViewHolder>() {

    class MentalHealthViewHolder(val binding: RowMentalHealthBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MentalHealthViewHolder {
        return MentalHealthViewHolder(
            RowMentalHealthBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: MentalHealthViewHolder, position: Int) {
        val model = list[position]
        holder.binding.tvQuestion.text = (model[DefinedParams.NAME] as String?) ?: ""
    }

    override fun getItemCount(): Int {
        return list.size
    }

}