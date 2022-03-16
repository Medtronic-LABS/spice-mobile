package com.mdtlabs.ncd.ui.medicalreview

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.data.model.MedicationSearchRespModel
import com.mdtlabs.ncd.databinding.MedicationListAdapterBinding

class MedicationAdapter : RecyclerView.Adapter<MedicationAdapter.ViewHolder>() {

    private var adapterList = ArrayList<MedicationSearchRespModel.MedicationData>()

    inner class ViewHolder(val binding: MedicationListAdapterBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {

        override fun onClick(mView: View?) {
            when (mView) {
                binding.root -> {
                }
                binding.ivRemoveMedication -> {
                    notifyItemRemoved(layoutPosition)
                }
                binding.ivDeleteMedication -> {
                }
            }
        }

        fun bind(position: Int, item: MedicationSearchRespModel.MedicationData) {
            binding.apply {
                ivRemoveMedication?.setOnClickListener(this@ViewHolder)
                ivDeleteMedication?.setOnClickListener(this@ViewHolder)
            }
        }
    }

    fun setData(medicationData: MedicationSearchRespModel.MedicationData) {
        adapterList.add(medicationData)
        notifyItemRangeChanged(0, adapterList.size)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            MedicationListAdapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        adapterList.let {
            holder.bind(position, it[position])
        }
    }

    override fun getItemCount(): Int = adapterList.size
}