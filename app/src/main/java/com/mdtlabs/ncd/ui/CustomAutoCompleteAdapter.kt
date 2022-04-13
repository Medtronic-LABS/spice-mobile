package com.mdtlabs.ncd.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Filter
import android.widget.Filterable
import com.mdtlabs.ncd.databinding.AutoCompleteAdapterBinding

class CustomAutoCompleteAdapter(
    context: Context,
    resource: Int,
    objects: ArrayList<String>
) : ArrayAdapter<String>(context, resource, objects), Filterable {

    private val itemsList: MutableList<String> = ArrayList(objects)
    private var originalList: List<String> = ArrayList(objects)

    override fun getCount(): Int {
        return itemsList.size
    }

    override fun getItem(position: Int): String {
        return itemsList[position]
    }

    override fun getItemId(position: Int): Long {
        return position.toLong()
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
            myHolder.binding.root.tag = myHolder
        } else
            myHolder = convertView.tag as ViewHolder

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
            override fun convertResultToString(resultValue: Any): String {
                return (resultValue as String)
            }

            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val filterResults = FilterResults()
                if (constraint != null) {
                    val citySuggestion: MutableList<String> = ArrayList()
                    for (city in originalList) {
                        if (city.lowercase().startsWith(constraint.toString().lowercase())
                        ) {
                            citySuggestion.add(city)
                        }
                    }
                    filterResults.values = citySuggestion
                    filterResults.count = citySuggestion.size
                }
                return filterResults
            }

            override fun publishResults(
                constraint: CharSequence?,
                results: FilterResults
            ) {
                itemsList.clear()
                if (results.count > 0) {
                    for (result in results.values as List<*>) {
                        if (result is String) {
                            itemsList.add(result)
                        }
                    }
                    notifyDataSetChanged()
                } else if (constraint == null) {
                    itemsList.addAll(originalList)
                    notifyDataSetInvalidated()
                }
            }
        }
    }
}