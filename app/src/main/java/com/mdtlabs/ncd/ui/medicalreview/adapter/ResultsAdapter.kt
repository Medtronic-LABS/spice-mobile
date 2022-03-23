package com.mdtlabs.ncd.ui.medicalreview.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.mdtlabs.ncd.databinding.SummaryLayoutBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams

class ResultsAdapter : BaseAdapter() {

    private var dataList = ArrayList<HashMap<String, Any>>()

    override fun getCount(): Int = dataList.size

    override fun getItem(position: Int): HashMap<String,Any> = dataList[position]

    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    override fun getView(position: Int, convertView: View?, viewGroup: ViewGroup): View {
        val myHolder: ViewHolder

        if (convertView == null) {
            val binding = SummaryLayoutBinding.inflate(
                LayoutInflater.from(viewGroup.context),
                viewGroup,
                false
            )
            myHolder = ViewHolder(binding)
            myHolder.bind(position, getItem(position))
            myHolder.binding.root.tag = myHolder
        } else
            myHolder = convertView.getTag() as ViewHolder

        return myHolder.binding.root
    }

    class ViewHolder(val binding: SummaryLayoutBinding) : View.OnClickListener {
        override fun onClick(mView: View?) {
            when (mView) {
                binding.root -> {}
            }
        }

        fun bind(position: Int, item: HashMap<String, Any>) {

            if(item.containsKey(DefinedParams.NAME)) {
                binding.tvKey.text = item[DefinedParams.NAME] as String? ?: "-"
            }
            val strBuilder = StringBuilder()
            if(item.containsKey(DefinedParams.Result_Value)) {
                strBuilder.append(item[DefinedParams.Result_Value] as String? ?: "")
            }
            strBuilder.append(" ")
            if(item.containsKey(DefinedParams.Unit)) {
                strBuilder.append(item[DefinedParams.Unit] as String? ?: "")
            }

            binding.tvValue.text = strBuilder.toString()
        }
    }
}