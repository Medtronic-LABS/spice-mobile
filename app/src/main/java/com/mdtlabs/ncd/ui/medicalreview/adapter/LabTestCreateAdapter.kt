package com.mdtlabs.ncd.ui.medicalreview

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.data.model.LabTestModel
import com.mdtlabs.ncd.databinding.InvestigationAdapterBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.medicalreview.adapter.ResultsAdapter
import timber.log.Timber

class LabTestCreateAdapter(
    private val anInterface: LabTestInterface
) :
    RecyclerView.Adapter<LabTestCreateAdapter.ViewHolder>() {

    private var adapterList = ArrayList<LabTestModel>()
    private var selectedItem: String = ""

    inner class ViewHolder(val binding: InvestigationAdapterBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {
        val context: Context = binding.root.context

        fun bind(position: Int, item: LabTestModel) {

            binding.tvTestName.text = item.labtest_name ?: "-"
            binding.tvRefOn.text = "-"
            binding.tvTestedOn.text = "-"

            item.referred_date?.let {
                binding.tvRefOn.text = DateUtils.convertDateTimeToDate(
                    it,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                )
            }

            item.result_date?.let {
                binding.tvTestedOn.text = DateUtils.convertDateTimeToDate(
                    it,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                )
            }
            binding.tvRefBy.text = "-"
            if (item._id != null) {
                item.referred_by?.let { map ->
                    var text = ""
                    if (map is Map<*, *>) {
                        if (map.containsKey(DefinedParams.First_Name))
                            text = map[DefinedParams.First_Name] as String
                        if (map.containsKey(DefinedParams.Last_Name))
                            text = "$text ${map[DefinedParams.Last_Name] as String}"
                    }

                    binding.tvRefBy.text = text
                }
            }

            binding.tvRefBy.setTextColor(getTextColor(context, item.referred_by))

            binding.tvValue.text = context.getString(R.string.not_available)
            item.result_update_by?.let { map ->
                var text = ""
                if (map.containsKey(DefinedParams.First_Name))
                    text = map[DefinedParams.First_Name] as String
                if (map.containsKey(DefinedParams.Last_Name))
                    text = "$text ${map[DefinedParams.Last_Name] as String}"

                binding.tvValue.text = text
            }
            binding.tvValue.setTextColor(getTextColor(context, item.result_update_by))

            binding.ivDelete.visibility = View.GONE
            binding.ivDropDown.visibility =
                if (item.referred_by != null && !item.referred_date.isNullOrEmpty()) View.VISIBLE else View.GONE

            binding.ivEdit.visibility =
                if (item.referred_date != null && item.result_date.isNullOrEmpty()) View.VISIBLE else View.GONE

            binding.ivEdit.setOnClickListener(this)
            binding.ivDropDown.setOnClickListener(this)

            binding.ivRemove.visibility = if (item.is_reviewed == true) View.GONE else View.VISIBLE

            if (item._id == selectedItem) {
                binding.resultsLayout.visibility = View.VISIBLE
                if ((item.resultDetails?.size ?: 0) > 0) {
                    binding.resultsGrid.visibility = View.VISIBLE
                    val resultAdapter = ResultsAdapter(item.resultDetails!!)
                    binding.resultsGrid.layoutManager = GridLayoutManager(context, 2, RecyclerView.VERTICAL, false)
                    binding.resultsGrid.adapter = resultAdapter
                } else {
                    binding.resultsLayout.visibility = View.GONE
                }
            } else {
                binding.resultsLayout.visibility = View.GONE
                item.resultDetails = null
            }
        }

        override fun onClick(mView: View?) {
            when (mView) {
                binding.ivRemove -> {
                }

                binding.ivEdit -> {
                    if (layoutPosition < adapterList.size) {
                        adapterList[layoutPosition].let { anInterface.onItemSelected(it, isRemove = false, loadResult = false) }
                    }
                }

                binding.ivDropDown -> {
                    if (binding.resultsLayout.visibility == View.GONE) {
                        if (layoutPosition < adapterList.size) {
                            selectedItem = adapterList[layoutPosition]._id ?: ""
                            adapterList[layoutPosition].let {
                                anInterface.onItemSelected(
                                    it,
                                    isRemove = false,
                                    loadResult = true
                                )
                            }
                        }
                    } else {
                        binding.resultsLayout.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun getTextColor(context: Context, enteredBy: Any?): Int {
        return if (enteredBy == null) context.getColor(R.color.disabled_text_color) else context.getColor(
            R.color.navy_blue
        )
    }

    fun setData(model: LabTestModel) {
        adapterList.add(0, model)
        notifyItemRangeChanged(0, adapterList.size)
    }

    fun getData() = adapterList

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

    fun submitData(list: java.util.ArrayList<LabTestModel>) {
        adapterList.clear()
        adapterList.addAll(list)
        notifyItemRangeChanged(0, adapterList.size)
    }

    fun showResultDetails(resultsData: List<Map<String, Any>>) {
        adapterList.find { it._id == selectedItem }?.let { model ->
            model.resultDetails = ArrayList(resultsData)
        }
        notifyItemRangeChanged(0, adapterList.size)
    }
}