package com.mdtlabs.ncd.ui.medicalreview.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.appextensions.capitalizeFirstChar
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.databinding.LabTestResultItemBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams

class LabTestResultsAdapter :
    RecyclerView.Adapter<LabTestResultsAdapter.ActivitiesViewHolder>() {

    private val resultsList: ArrayList<HashMap<String, Any>> = ArrayList()
    private val errorFields = HashMap<String, AppCompatTextView>()

    class ActivitiesViewHolder(val binding: LabTestResultItemBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val context: Context = binding.root.context
    }

    fun setData(inputList: ArrayList<HashMap<String, Any>>) {
        resultsList.addAll(inputList)
        notifyItemRangeChanged(0, resultsList.size)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivitiesViewHolder {
        return ActivitiesViewHolder(
            LabTestResultItemBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ActivitiesViewHolder, position: Int) {
        val data = resultsList[position]
        holder.binding.tvTitleLbl.text = data[DefinedParams.NAME] as String? ?: "-"
        holder.binding.tvTitleLbl.capitalizeFirstChar()
        holder.binding.tvTitleLbl.markMandatory()
        errorFields[data[DefinedParams.Primary_Id] as String] = holder.binding.tvError
        holder.binding.tvTitleLbl.addTextChangedListener { editable ->
            val map = resultsList[position]
            if (editable.isNullOrEmpty()) {
                if (map.containsKey(DefinedParams.Result_Value))
                    map.remove(DefinedParams.Result_Value)
            } else {
                map[DefinedParams.Result_Value] = editable.toString()
            }
        }

        holder.binding.etValue.addTextChangedListener { editable ->
            val map = resultsList[position]
            if (editable.isNullOrEmpty()) {
                if (map.containsKey(DefinedParams.Result_Value)) {
                    map.remove(DefinedParams.Result_Value)
                    holder.binding.tvError.visibility = View.VISIBLE
                }
            } else {
                map[DefinedParams.Result_Value] = editable.toString()
                holder.binding.tvError.visibility = View.GONE
            }
        }
        holder.binding.etUnit.addTextChangedListener { editable ->
            val map = resultsList[position]
            if (editable.isNullOrEmpty()) {
                if (map.containsKey(DefinedParams.Unit))
                    map.remove(DefinedParams.Unit)
            } else {
                map[DefinedParams.Unit] = editable.toString()
            }
        }
    }

    override fun getItemCount(): Int {
        return resultsList.size
    }

    fun validateInputs(): Boolean {
        var isValid = true
        resultsList.forEachIndexed { index, hashMap ->
            if (hashMap.containsKey(DefinedParams.Result_Value)) {
                if ((hashMap[DefinedParams.Result_Value] as String?).isNullOrEmpty()) {
                    errorFields[hashMap[DefinedParams.Primary_Id]]?.visibility = View.VISIBLE
                    isValid = false
                }
            } else {
                errorFields[hashMap[DefinedParams.Primary_Id]]?.visibility = View.VISIBLE
                isValid = false
            }
        }

        return isValid
    }
}