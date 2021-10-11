package com.mdtlabs.ncd.ui.formsupport.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.databinding.RowSpinnerSelectionBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.formsupport.listener.SpinnerListener

class SpinnerSelectionAdapter(
    private val itemList: ArrayList<Map<String, Any>>,
    private val listener: SpinnerListener
) :
    RecyclerView.Adapter<SpinnerSelectionAdapter.SpinnerSelectionViewHolder>() {

    class SpinnerSelectionViewHolder(val binding: RowSpinnerSelectionBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SpinnerSelectionViewHolder {
        return SpinnerSelectionViewHolder(
            RowSpinnerSelectionBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: SpinnerSelectionViewHolder, position: Int) {
        val item = itemList[position]
        holder.binding.spinnerName.text = item[DefinedParams.NAME] as String? ?: ""
        holder.binding.spinnerName.setOnClickListener {
            listener.onSpinnerItemSelected(item)
        }
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

}