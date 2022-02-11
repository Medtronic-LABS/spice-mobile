package com.mdtlabs.ncd.ui.medicalreview

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.data.model.LabTestModel
import com.mdtlabs.ncd.databinding.InvestigationAdapterBinding

class LabTestCreateAdapter : RecyclerView.Adapter<LabTestCreateAdapter.ViewHolder>() {

    private var adapterList = ArrayList<LabTestModel>()

    inner class ViewHolder(val binding: InvestigationAdapterBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {
        val mContext = binding.root.context

        override fun onClick(mView: View?) {
            when (mView) {
                binding.root -> {
                    //add name to list & show in bottom

                }
            }
        }

        fun bind(position:Int, item: LabTestModel) {

            item.canDelete?.let { binding.ivDelete?.visibility = if(it) View.VISIBLE else View.GONE }

            item.canEdit?.let { binding.ivEdit?.visibility = if(it) View.VISIBLE else View.GONE }

            item.canRemove?.let { binding.ivRemove?.visibility = if(it) View.VISIBLE else View.GONE }

            if(position % 2 == 0)
                binding.ivRemove?.visibility = View.GONE

            if(position % 3 == 0)
                binding.ivDelete?.visibility = View.VISIBLE

            if(position == 0)
                binding.ivEdit?.visibility = View.GONE
        }
    }

    fun setData()
    {
        adapterList.add(LabTestModel())
        notifyItemRangeChanged(0, adapterList.size)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            InvestigationAdapterBinding.inflate(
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

    override fun getItemCount(): Int = adapterList.size ?: 0
}