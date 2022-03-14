package com.mdtlabs.ncd.formgeneration.formsupport.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.data.ui.MentalHealthOption
import com.mdtlabs.ncd.databinding.RowMentalHealthBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.UIConstants

class MentalHealthAdapter(
    val list: ArrayList<MentalHealthOption>,
    val id: String,
    private val callback: ((question: String, questionId: String, option: String, id: String, answerId: String) -> Unit?)? = null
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
        setOptionsTagId(holder, model)
        val question = (model.map[DefinedParams.NAME] as String?) ?: ""
        holder.binding.tvQuestion.text = question
        holder.binding.tvQuestion.markMandatory()
        val questionId = (model.map[DefinedParams.Primary_Id] as String?) ?: ""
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
            val answerId = it?.tag?.toString() ?: ""
            callback?.invoke(question, questionId, DefinedParams.NotAtAll, id, answerId)
        }
        holder.binding.btnMoreThanHalfDay.setOnClickListener {
            model.selectedOption = DefinedParams.MoreThanHalfADay
            notifyItemChanged(position)
            val answerId = it?.tag?.toString() ?: ""
            callback?.invoke(question, questionId, DefinedParams.MoreThanHalfADay, id, answerId)
        }
        holder.binding.btnSeveralDays.setOnClickListener {
            model.selectedOption = DefinedParams.SeveralDays
            notifyItemChanged(position)
            val answerId = it?.tag.toString()
            callback?.invoke(question, questionId, DefinedParams.SeveralDays, id, answerId)
        }
        holder.binding.btnNearlyEveryDay.setOnClickListener {
            model.selectedOption = DefinedParams.NearlyEveryDay
            notifyItemChanged(position)
            val answerId = it?.tag?.toString() ?: ""
            callback?.invoke(question, questionId, DefinedParams.NearlyEveryDay, id, answerId)
        }
    }

    private fun setOptionsTagId(
        holder: MentalHealthViewHolder,
        model: MentalHealthOption
    ) {
        if (model.map.containsKey(UIConstants.OptionsList) && model.map[UIConstants.OptionsList] is List<*>) {
            val optionsList =
                model.map[UIConstants.OptionsList] as List<*>//as List<Map<String,Any>>

            optionsList.forEach { element ->
                if (element is Map<*, *>) {
                    if (element.containsKey(DefinedParams.NAME) && element.containsKey(DefinedParams.Primary_Id)) {
                        (element[DefinedParams.NAME] as String).let { name ->
                            (element[DefinedParams.Primary_Id] as String).let { id ->
                                when (name.lowercase()) {
                                    DefinedParams.NotAtAll.lowercase() -> {
                                        holder.binding.btnNotAtAll.tag = id
                                    }
                                    DefinedParams.SeveralDays.lowercase() -> {
                                        holder.binding.btnSeveralDays.tag = id
                                    }
                                    DefinedParams.MoreThanHalfADay.lowercase() -> {
                                        holder.binding.btnMoreThanHalfDay.tag = id
                                    }
                                    DefinedParams.NearlyEveryDay.lowercase() -> {
                                        holder.binding.btnNearlyEveryDay.tag = id
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun getItemCount(): Int {
        return list.size
    }

}