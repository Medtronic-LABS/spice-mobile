package com.medtroniclabs.spice.ui.medicalreview.nutritionist

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.data.model.LifeStyleManagement
import com.medtroniclabs.spice.databinding.LayoutNutritionistHistoryAdapterBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams

class NutritionistHistoryAdapter(val list: ArrayList<LifeStyleManagement>) :
    RecyclerView.Adapter<NutritionistHistoryAdapter.NutritionistViewHolder>() {

    inner class NutritionistViewHolder(val binding: LayoutNutritionistHistoryAdapterBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {
        val context: Context = binding.root.context

        init {
            binding.clRoot.safeClickListener(this)
        }

        fun bind(model: LifeStyleManagement) {
            //Referred For
            val clinicalProgramList = ArrayList<String>()
            model.lifestyle?.forEach {
                val program = (it as Map<*, *>)[DefinedParams.NAME]
                if (program is String)
                    clinicalProgramList.add(program)
            }
            binding.tvReferredFor.text = clinicalProgramList.joinToString(separator = ", ")

            //Referred Date
            binding.tvReferredDate.text = DateUtils.convertDateTimeToDate(
                model.referred_date,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                DateUtils.DATE_FORMAT_ddMMMyyyy
            )

            //Ordered By
            val referredBy = model.referred_by as Map<*, *>
            var firstName = ""
            var lastName = ""
            if (referredBy[DefinedParams.FirstName] is String) {
                firstName = referredBy[DefinedParams.FirstName].toString()
            }
            if (referredBy[DefinedParams.LastName] is String) {
                lastName = referredBy[DefinedParams.LastName].toString()
            }
            binding.tvReferredBy.text = "$firstName $lastName"

            //Clinical Notes
            binding.tvClinicalNotes.text =
                if (model.clinician_note.isNullOrBlank())
                    context.getString(R.string.separator_hyphen)
                else
                    model.clinician_note

            //Lifestyle Assessment
            binding.tvLifestyleAssessment.text =
                if (model.lifestyle_assessment.isNullOrBlank()) context.getString(R.string.separator_hyphen) else model.lifestyle_assessment

            //Other Notes
            binding.tvOtherNotes.text =
                if (model.other_note.isNullOrBlank()) context.getString(R.string.separator_hyphen) else model.other_note

            if (model.is_expanded) {
                binding.clBody.visibility = View.VISIBLE
                binding.ivArrow.rotation = 180f
            } else {
                binding.clBody.visibility = View.GONE
                binding.ivArrow.rotation = 0f
            }
        }

        override fun onClick(view: View?) {
            when (view?.id) {
                R.id.clRoot -> {
                    list.forEachIndexed { index, element ->
                        if (index == layoutPosition)
                            element.is_expanded = !element.is_expanded
                    }
                    notifyItemChanged(layoutPosition)
                }
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): NutritionistViewHolder {
        return NutritionistViewHolder(
            LayoutNutritionistHistoryAdapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: NutritionistViewHolder, position: Int) {
        list.let {
            holder.bind(it[position])
        }
    }

    override fun getItemCount(): Int {
        return list.size
    }
}