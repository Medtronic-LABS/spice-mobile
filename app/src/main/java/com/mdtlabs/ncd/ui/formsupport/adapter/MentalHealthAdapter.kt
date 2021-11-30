package com.mdtlabs.ncd.ui.formsupport.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.data.ui.MentalHealthOption
import com.mdtlabs.ncd.databinding.RowMentalHealthBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams

class MentalHealthAdapter(
    val list: ArrayList<MentalHealthOption>,
    val id: String,
    private val callback: ((question: String, option: String, id: String) -> Unit?)? = null
) :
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
        val question = (model.map[DefinedParams.NAME] as String?) ?: ""
        holder.binding.tvQuestion.text = question
        val isMandatory = (model.map[DefinedParams.isMandatory] as Boolean?) ?: false
        if (isMandatory) {
            holder.binding.tvQuestion.markMandatory()
        }
        holder.binding.btnNotAtAll.isSelected =
            model.selectedOption != null && model.selectedOption.equals(DefinedParams.NotAtAll)
        holder.binding.btnMoreThanHalfDay.isSelected =
            model.selectedOption != null && model.selectedOption.equals(DefinedParams.MoreThanHalfADay)
        holder.binding.btnSeveralDays.isSelected =
            model.selectedOption != null && model.selectedOption.equals(DefinedParams.SeveralDays)
        holder.binding.btnNearlyEveryDay.isSelected =
            model.selectedOption != null && model.selectedOption.equals(DefinedParams.NearlyEveryDay)
        holder.binding.btnNotAtAll.setOnClickListener {
            model.selectedOption = DefinedParams.NotAtAll
            notifyItemChanged(position)
            callback?.invoke(question, DefinedParams.NotAtAll, id)
        }
        holder.binding.btnMoreThanHalfDay.setOnClickListener {
            model.selectedOption = DefinedParams.MoreThanHalfADay
            notifyItemChanged(position)
            callback?.invoke(question, DefinedParams.MoreThanHalfADay, id)
        }
        holder.binding.btnSeveralDays.setOnClickListener {
            model.selectedOption = DefinedParams.SeveralDays
            notifyItemChanged(position)
            callback?.invoke(question, DefinedParams.SeveralDays, id)
        }
        holder.binding.btnNearlyEveryDay.setOnClickListener {
            model.selectedOption = DefinedParams.NearlyEveryDay
            notifyItemChanged(position)
            callback?.invoke(question, DefinedParams.NearlyEveryDay, id)

        }


    }

    override fun getItemCount(): Int {
        return list.size
    }

}