package com.mdtlabs.ncd.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.CompoundButton
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.DiagnosisItemLayoutBinding

class DiagnosisAdapter(
    val diagnosisList: ArrayList<String>,
    val callback: ((listOfDiagnosis: List<String>) -> Unit?)
) :
    RecyclerView.Adapter<DiagnosisAdapter.DiagnosisViewHolder>() {

    val listOfDiagnosis: ArrayList<String> = ArrayList()
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DiagnosisViewHolder {
        return DiagnosisViewHolder(
            DiagnosisItemLayoutBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: DiagnosisViewHolder, position: Int) {
        holder.binding.diagnosis.text = diagnosisList[position]
        holder.binding.diagnosis.setChipBackgroundColorResource(R.color.diagnosis_confirmation_selector)
        holder.binding.diagnosis.chipStrokeWidth = 1f
    }

    override fun getItemCount(): Int {
        return diagnosisList.size
    }

    inner class DiagnosisViewHolder(val binding: DiagnosisItemLayoutBinding) :
        RecyclerView.ViewHolder(binding.root), CompoundButton.OnCheckedChangeListener {
        val context: Context = binding.root.context

        init {
            binding.diagnosis.setOnCheckedChangeListener(this)
        }

        override fun onCheckedChanged(button: CompoundButton?, isChecked: Boolean) {
            if (isChecked) {
                binding.diagnosis.typeface = ResourcesCompat.getFont(context, R.font.inter_bold)
                binding.diagnosis.chipStrokeWidth = 0f
                listOfDiagnosis.add(binding.diagnosis.text.toString())
                callback.invoke(listOfDiagnosis)
            } else {
                binding.diagnosis.typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
                binding.diagnosis.chipStrokeWidth = 1f
                listOfDiagnosis.remove(binding.diagnosis.text.toString())
                callback.invoke(listOfDiagnosis)
            }
        }
    }

}