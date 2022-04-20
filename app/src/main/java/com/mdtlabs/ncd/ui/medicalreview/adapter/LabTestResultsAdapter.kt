package com.mdtlabs.ncd.ui.medicalreview.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.appextensions.capitalizeFirstChar
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.databinding.LabTestResultItemBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams

class LabTestResultsAdapter :
    RecyclerView.Adapter<LabTestResultsAdapter.ActivitiesViewHolder>() {

    private val resultsList: ArrayList<HashMap<String, Any>> = ArrayList()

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

    fun getResultsList() = resultsList

    override fun onBindViewHolder(holder: ActivitiesViewHolder, position: Int) {
        val data = resultsList[position]
        holder.binding.tvTitleLbl.text = data[DefinedParams.NAME] as String? ?: "-"
        holder.binding.tvTitleLbl.capitalizeFirstChar()
        holder.binding.tvTitleLbl.markMandatory()
        holder.binding.tvUnitLbl.markMandatory()

        if (data.containsKey(DefinedParams.Result_Value))
            holder.binding.etValue.setText(data[DefinedParams.Result_Value] as String)

        if (data.containsKey(DefinedParams.Unit))
            holder.binding.etUnit.setText(data[DefinedParams.Unit] as String)

        holder.binding.etValue.addTextChangedListener { editable ->
            if (editable.isNullOrEmpty()) {
                if (data.containsKey(DefinedParams.Result_Value)) {
                    data.remove(DefinedParams.Result_Value)
                    data[DefinedParams.Is_Valid] = false
                    holder.binding.tvError.visibility = View.VISIBLE
                }
            } else {
                data[DefinedParams.Result_Value] = editable.toString()
                holder.binding.tvError.visibility = View.GONE
                data[DefinedParams.Is_Valid] = true
            }
        }
        holder.binding.etUnit.addTextChangedListener { editable ->
            if (editable.isNullOrEmpty()) {
                if (data.containsKey(DefinedParams.Unit))
                    data.remove(DefinedParams.Unit)
            } else {
                data[DefinedParams.Unit] = editable.toString()
            }
        }
    }

    override fun getItemCount(): Int {
        return resultsList.size
    }

    fun validateInputs(): Boolean {
        var isValid = true
        resultsList.forEachIndexed { index, hashMap ->
            if (hashMap.containsKey(DefinedParams.Result_Value) && hashMap.containsKey(DefinedParams.Unit)) {
                if ((hashMap[DefinedParams.Result_Value] as String?).isNullOrEmpty()
                    || (hashMap[DefinedParams.Unit] as String?).isNullOrEmpty()) {
                    hashMap[DefinedParams.Is_Valid] = false
                    isValid = false
                } else
                    hashMap[DefinedParams.Is_Valid] = true
            } else {
                hashMap[DefinedParams.Is_Valid] = false
                isValid = false
            }
        }

        return isValid
    }
}