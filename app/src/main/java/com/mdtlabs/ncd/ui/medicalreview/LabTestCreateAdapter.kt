package com.mdtlabs.ncd.ui.medicalreview

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.data.model.LabTestModel
import com.mdtlabs.ncd.databinding.InvestigationAdapterBinding

class LabTestCreateAdapter : RecyclerView.Adapter<LabTestCreateAdapter.ViewHolder>() {

    private var adapterList = ArrayList<LabTestModel>()

    inner class ViewHolder(val binding: InvestigationAdapterBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {
        val context: Context = binding.root.context

        override fun onClick(mView: View?) {
            when (mView) {
                binding.tvTestName -> {

                }
            }
        }

        fun bind(position: Int, item: LabTestModel) {

            binding.tvTestName.text = item.testName ?: "-"
            binding.tvRefOn.text = "-"
            binding.tvTestedOn.text = "-"

            item.referredOn?.let {
                binding.tvRefOn.text = DateUtils.convertDateTimeToDate(
                    it,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                )
            }

            item.testedOn?.let {
                binding.tvTestedOn.text = DateUtils.convertDateTimeToDate(
                    it,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                )
            }

            binding.tvRefBy.text = item.referredBy ?: "-"
            binding.tvRefBy.setTextColor(getTextColor(context, item.referredBy))

            binding.tvValue.text = item.enteredBy ?: context.getString(R.string.not_available)
            binding.tvValue.setTextColor(getTextColor(context, item.enteredBy))

            binding.ivDelete.visibility = View.GONE
            binding.ivDropDown.visibility =
                if (item.is_referred == true && !item.testedOn.isNullOrEmpty()) View.VISIBLE else View.GONE

            binding.ivEdit.visibility =
                if (item.is_referred == true && !item.testedOn.isNullOrEmpty()) View.VISIBLE else View.GONE

            binding.ivRemove.visibility = if (item.is_reviewed == true) View.GONE else View.VISIBLE
        }
    }

    private fun getTextColor(context: Context, enteredBy: Any?): Int {
        return if(enteredBy == null) context.getColor(R.color.disabled_text_color) else context.getColor(R.color.navy_blue)
    }

    fun setData(model: LabTestModel) {
        adapterList.add(model)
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

    override fun getItemCount(): Int = adapterList.size
}