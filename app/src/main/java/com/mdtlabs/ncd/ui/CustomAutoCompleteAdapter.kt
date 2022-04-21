package com.mdtlabs.ncd.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import com.mdtlabs.ncd.databinding.AutoCompleteAdapterBinding

class CustomAutoCompleteAdapter(
    context: Context,
    resource: Int,
    objects: ArrayList<String>
) : ArrayAdapter<String>(context, resource, objects) {

    private val itemsList: MutableList<String> = ArrayList(objects)

    fun updateDataList(objects: ArrayList<String>) {
        itemsList.clear()
        itemsList.addAll(objects)
        notifyDataSetChanged()
    }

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
        val view: View
        val myHolder: ViewHolder
        if (convertView == null) {
            val binding = AutoCompleteAdapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            view = binding.root
            myHolder = ViewHolder(binding)
            myHolder.bind(getItem(position))
            view.tag = myHolder
        } else {
            view = convertView
            myHolder = convertView.tag as ViewHolder
            myHolder.bind(getItem(position))
        }
        return view
    }

    class ViewHolder(val binding: AutoCompleteAdapterBinding) {
        fun bind(item: String) {
            binding.tvTitle.text = item
        }
    }
}