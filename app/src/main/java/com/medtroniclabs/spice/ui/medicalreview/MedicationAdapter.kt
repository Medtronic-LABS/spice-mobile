package com.medtroniclabs.spice.ui.medicalreview

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.data.model.PrescriptionModel
import com.medtroniclabs.spice.databinding.MedicationListAdapterBinding

class MedicationAdapter(
    private val medicationLists: ArrayList<PrescriptionModel>,
    private val medicationListener: MedicationListener
) :
    RecyclerView.Adapter<MedicationAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: MedicationListAdapterBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener {

        override fun onClick(mView: View?) {
            when (mView) {
                binding.root -> {
                }
                binding.ivDeleteMedication -> {
                    medicationListener.deleteMedication(
                        layoutPosition,
                        medicationLists[layoutPosition]._id
                    )
                }
                binding.ivEditMedication -> {
                    binding.apply {
                        tvDosage.visibility = View.GONE
                        etDosage.visibility = View.VISIBLE

                        tvFrequency.visibility = View.GONE
                        spinnerFrequency.visibility = View.VISIBLE

                        tvPrescribedDays.visibility = View.GONE
                        etPrescribedDays.visibility = View.VISIBLE

                        tvInformation.visibility = View.GONE
                        etInstruction.visibility = View.VISIBLE

                        ivDeleteMedication.visibility = View.VISIBLE
                        ivEditMedication.visibility = View.GONE
                        ivResetMedication.visibility = View.VISIBLE
                        ivRemoveMedication.visibility = View.GONE
                    }
                }
                binding.ivResetMedication -> {
                    binding.apply {
                        tvDosage.visibility = View.VISIBLE
                        etDosage.visibility = View.GONE

                        tvFrequency.visibility = View.VISIBLE
                        spinnerFrequency.visibility = View.GONE

                        tvPrescribedDays.visibility = View.VISIBLE
                        etPrescribedDays.visibility = View.GONE

                        tvInformation.visibility = View.VISIBLE
                        etInstruction.visibility = View.GONE

                        ivDeleteMedication.visibility = View.VISIBLE
                        ivEditMedication.visibility = View.VISIBLE
                        ivResetMedication.visibility = View.GONE
                        ivRemoveMedication.visibility = View.GONE

                        //If the value edited, to reset the prescribed value
                        etDosage.text?.clear()
                        etPrescribedDays.text?.clear()
                        etInstruction.text?.clear()
                        etDosage.append(etDosage.tag as String)
                        etPrescribedDays.append(etPrescribedDays.tag as String)
                        etInstruction.append(etInstruction.tag as String)
                    }
                }
                binding.ivRemoveMedication -> {
                    medicationLists.removeAt(layoutPosition)
                    notifyItemRemoved(layoutPosition)
                    medicationListener.updateView(medicationLists.size == 0)
                }
                binding.tvPrescribedSince -> {
                    medicationListener.openMedicalHistory(medicationLists[layoutPosition]._id ?: "")
                }
            }
        }

        fun bind(position: Int, item: PrescriptionModel) {
            val isNew = item.prescribed_since.isNullOrEmpty()

            //Important mapping
            binding.clHeader.tag = item

            binding.apply {
                with(item) {
                    tvMedicationName.text = medication_name

                    val dosage: String = dosage_unit_value ?: ""
                    tvDosage.text = dosage
                    etDosage.setText(dosage)
                    etDosage.tag = dosage

                    tvUnit.text = getDosageUnit(dosage_unit_name ?: "")

                    tvForm.text = dosage_form_name

                    val frequency: String = dosage_frequency_name ?: ""
                    tvFrequency.text = frequency
                    val c = spinnerFrequency.context
                    val frequencyAdapter = arrayListOf("ASA", "BPH", "CXR", "DKA")
                    spinnerFrequency.adapter =
                        ArrayAdapter(c, R.layout.layout_spinner, frequencyAdapter)
                    spinnerFrequency.tag = frequency

                    val prescribedDays: String = prescribed_days?.toString() ?: ""
                    val remainingDays = prescription_remaning_days ?: 0
                    val daysLeft = if (remainingDays > 1) " Days Left" else " Day Left"
                    val completed = "Completed"
                    val resultedString: String
                    if (remainingDays > 0) {
                        resultedString = "$prescribedDays - $remainingDays$daysLeft"
                        tvPrescribedDays.setTextColor(
                            ContextCompat.getColor(
                                tvPrescribedDays.context,
                                R.color.black
                            )
                        )
                        ivPrescriptionCompleted.visibility = View.GONE
                    } else {
                        resultedString = "$prescribedDays - $completed"
                        tvPrescribedDays.setTextColor(
                            ContextCompat.getColor(
                                tvPrescribedDays.context,
                                R.color.medium_high_risk_color
                            )
                        )
                        ivPrescriptionCompleted.visibility = View.VISIBLE
                    }
                    tvPrescribedDays.text = resultedString
                    etPrescribedDays.setText(prescribedDays)
                    etPrescribedDays.tag = prescribedDays

                    val information: String = instruction_note ?: ""
                    tvInformation.text = information
                    etInstruction.setText(information)
                    etInstruction.tag = information

                    prescribed_since?.let { prescribedSince ->
                        tvPrescribedSince.text = DateUtils.convertDateTimeToDate(
                            getTime(prescribedSince),
                            DateUtils.DATE_FORMAT_yyyyMMddHHmmss,
                            DateUtils.DATE_FORMAT_ddMMMyyyy
                        )
                    }

                    if (isNew) {
                        tvDosage.visibility = View.GONE
                        etDosage.visibility = View.VISIBLE

                        tvFrequency.visibility = View.GONE
                        spinnerFrequency.visibility = View.VISIBLE

                        tvPrescribedDays.visibility = View.GONE
                        etPrescribedDays.visibility = View.VISIBLE

                        tvInformation.visibility = View.GONE
                        etInstruction.visibility = View.VISIBLE

                        ivDeleteMedication.visibility = View.INVISIBLE
                        ivEditMedication.visibility = View.GONE
                        ivResetMedication.visibility = View.GONE
                        ivRemoveMedication.visibility = View.VISIBLE
                    } else {
                        tvDosage.visibility = View.VISIBLE
                        etDosage.visibility = View.GONE

                        tvFrequency.visibility = View.VISIBLE
                        spinnerFrequency.visibility = View.GONE

                        tvPrescribedDays.visibility = View.VISIBLE
                        etPrescribedDays.visibility = View.GONE

                        tvInformation.visibility = View.VISIBLE
                        etInstruction.visibility = View.GONE

                        ivDeleteMedication.visibility = View.VISIBLE
                        ivEditMedication.visibility = View.VISIBLE
                        ivResetMedication.visibility = View.GONE
                        ivRemoveMedication.visibility = View.GONE

                        tvPrescribedSince.paintFlags = Paint.UNDERLINE_TEXT_FLAG
                    }
                }

                ivDeleteMedication.safeClickListener(this@ViewHolder)
                ivEditMedication.safeClickListener(this@ViewHolder)
                ivResetMedication.safeClickListener(this@ViewHolder)
                ivRemoveMedication.safeClickListener(this@ViewHolder)
                tvPrescribedSince.safeClickListener(this@ViewHolder)
            }
        }
    }

    private fun getTime(dateFormat: String): String {
        return dateFormat.split("+")[0]
    }

    private fun getDosageUnit(dosageUnit: String): String {
        val dosage: String
        val str = dosageUnit.split(" ")
        dosage = str[0].trim()
        return dosage
    }

    fun setData(medicationData: PrescriptionModel) {
        medicationLists.add(0, medicationData)
        notifyItemRangeChanged(0, medicationLists.size)
    }

    fun deleteData(layoutPos: Int) {
        medicationLists.removeAt(layoutPos)
        notifyItemRemoved(layoutPos)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            MedicationListAdapterBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        medicationLists.let {
            holder.bind(position, it[position])
        }
    }

    override fun getItemCount(): Int = medicationLists.size
}