package com.medtroniclabs.spice.ui.screening.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.databinding.RadioListLayoutBinding
import com.medtroniclabs.spice.db.tables.CulturesEntity

class TranslationAdapter(
    private val languageList: ArrayList<CulturesEntity>,
    private var selectedCultureId : Long?,
    private val itemClickListener: OnItemClickListener
) :
    RecyclerView.Adapter<TranslationAdapter.TranslationViewHolder>() {

    private var selectedPosition: Int = -1

    inner class TranslationViewHolder(val binding: RadioListLayoutBinding) :
        RecyclerView.ViewHolder(binding.root)

    interface OnItemClickListener {
        fun onItemClick(selectedCulture: CulturesEntity)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TranslationViewHolder {
        return TranslationViewHolder(
            RadioListLayoutBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: TranslationViewHolder, position: Int) {
        val langModel = languageList[position]
        holder.binding.radioButton.isChecked = langModel.id == selectedCultureId
        holder.binding.radioButton.text = langModel.name

        holder.binding.radioButton.setOnClickListener{
            if(selectedPosition != position){
                selectedCultureId = langModel.id
                itemClickListener.onItemClick(langModel)
                notifyDataSetChanged()
            }
        }

        holder.binding.radioButton.setPadding(16, 0, 0, 0)
    }

    override fun getItemCount(): Int {
        return languageList.size
    }
}