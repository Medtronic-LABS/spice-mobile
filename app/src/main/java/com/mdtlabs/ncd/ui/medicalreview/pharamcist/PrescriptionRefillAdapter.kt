package com.mdtlabs.ncd.ui.medicalreview.pharamcist

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.data.model.FillPrescriptionListResponse
import com.mdtlabs.ncd.databinding.LayoutPrescriptionRefillAdapterBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams

class PrescriptionRefillAdapter(val list: ArrayList<FillPrescriptionListResponse>) :
    RecyclerView.Adapter<PrescriptionRefillAdapter.PrescriptionRefillViewHolder>() {

    class PrescriptionRefillViewHolder(val binding: LayoutPrescriptionRefillAdapterBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): PrescriptionRefillViewHolder {
        return PrescriptionRefillViewHolder(
            LayoutPrescriptionRefillAdapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: PrescriptionRefillViewHolder, position: Int) {
        val model = list[position]
        holder.binding.tvMedicationName.text = model.medication_name
        holder.binding.tvDosage.text =
            getDosageValue(model.dosage_unit_value, model.dosage_unit_name)
        holder.binding.tvFrequency.text = model.dosage_frequency_name
        holder.binding.tvMedicationPrescribedDays.text = "${model.remaining_prescription_days}"
        holder.binding.ivFormType.setImageDrawable(
            getFormDosage(
                model.dosage_form_name,
                holder.binding.root.context
            )
        )
        holder.binding.tvDaysFilled.setText("${model.prescription_filled_days ?: ""}")

        holder.binding.tvDaysFilled.addTextChangedListener {
            if (it.isNullOrEmpty()) {
                model.prescription_filled_days = null
            } else {
                model.prescription_filled_days = it.toString().toIntOrNull()
            }
        }

        holder.binding.clMedicationName.setOnClickListener {
            model.isSelected = !model.isSelected
            notifyItemChanged(position)
        }
        if (model.isSelected) {
            holder.binding.ivDropDown.setImageDrawable(
                ContextCompat.getDrawable(
                    holder.binding.root.context,
                    R.drawable.ic_drop_down_medium_blue
                )
            )
            holder.binding.prescriptionDropDown.visibility = View.VISIBLE
            holder.binding.tvMedicationName.setTextColor(
                ContextCompat.getColor(
                    holder.binding.root.context,
                    R.color.blue
                )
            )
        } else {
            holder.binding.ivDropDown.setImageDrawable(
                ContextCompat.getDrawable(
                    holder.binding.root.context,
                    R.drawable.ic_drop_down_grey
                )
            )
            holder.binding.prescriptionDropDown.visibility = View.GONE
            holder.binding.tvMedicationName.setTextColor(
                ContextCompat.getColor(
                    holder.binding.root.context,
                    R.color.black
                )
            )
        }

        holder.binding.tvPrescribedDate.text = DateUtils.convertDateTimeToDate(
            model.created_at,
            DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
            DateUtils.DATE_FORMAT_ddMMMyyyy
        )

        holder.binding.tvDosageForm.text = model.dosage_form_name
        holder.binding.tvBrand.text = model.brand_name
        holder.binding.tvClassification.text = model.classification_name

        holder.binding.etInstruction.setText(model.instruction_note)

        holder.binding.etInstruction.addTextChangedListener {
            if (it.isNullOrEmpty()) {
                model.instruction_note = ""
            } else {
                model.instruction_note = it.toString()
            }
            model.Instruction_updated = true
        }
    }

    private fun getFormDosage(dosageFormName: String, context: Context): Drawable? {

        when (dosageFormName) {
            DefinedParams.Injection_Injectable_Solution -> {
                return ContextCompat.getDrawable(context, R.drawable.ic_injection_form)
            }
            DefinedParams.Liquid_Oral -> {
                return ContextCompat.getDrawable(context, R.drawable.ic_syrup)
            }
            DefinedParams.Tablet -> {
                return ContextCompat.getDrawable(context, R.drawable.ic_tablet)
            }
            DefinedParams.Capsule -> {
                return ContextCompat.getDrawable(context, R.drawable.ic_capsule)
            }
        }
        return null
    }

    private fun getDosageValue(dosageUnitValue: String, dosageUnitName: String?): String {
        var text: String = dosageUnitValue
        dosageUnitName?.let {
            text += it
        }
        return text
    }

    override fun getItemCount(): Int {
        return list.size
    }
}