package com.mdtlabs.ncd.ui.medicalreview.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Filter
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.data.model.LabTestSearchResponse
import com.mdtlabs.ncd.databinding.AutoCompleteAdapterBinding

class AutoCompleteAdapter(context: Context) : ArrayAdapter<String>(context, R.layout.spinner_drop_down_item) {

    private var itemList = ArrayList<LabTestSearchResponse>()
    private var originalList = ArrayList<LabTestSearchResponse>()

    override fun getCount(): Int = itemList.size

    override fun getItem(position: Int): String = itemList[position].name ?: ""

    override fun getItemId(position: Int): Long = position.toLong()

    fun setData(itemList: ArrayList<LabTestSearchResponse>) {
        this.itemList = itemList
        originalList = itemList
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {

        val myHolder: ViewHolder

        if (convertView == null) {
            val binding = AutoCompleteAdapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            myHolder = ViewHolder(binding)
            myHolder.bind(position, getItem(position))
            myHolder.binding.root.setTag(myHolder)
        } else
            myHolder = convertView.getTag() as ViewHolder

        return myHolder.binding.root
    }

    class ViewHolder(val binding: AutoCompleteAdapterBinding) : View.OnClickListener {

        override fun onClick(mView: View?) {
            when (mView) {
                binding.root -> {
                    //add name to list & show in bottom

                }
            }
        }

        fun bind(position: Int, item: String) {

            binding.tvTitle.text = item
        }
    }

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun publishResults(
                constraint: CharSequence?,
                results: FilterResults?
            ) {
            }

            override fun performFiltering(charSeq: CharSequence?): FilterResults {
                val filterResults = FilterResults()
                filterResults.values = originalList
                filterResults.count = originalList.size
                return filterResults
            }
        }
    }
}