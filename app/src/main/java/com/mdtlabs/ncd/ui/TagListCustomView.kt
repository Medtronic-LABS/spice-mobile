package com.mdtlabs.ncd.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.CustomLayoutTagviewComponentBinding
import com.mdtlabs.ncd.db.tables.*


class TagListCustomView(
    val context: Context,
    private val chipGroup: ChipGroup,
    val callBack: ((isEmpty: Boolean) -> Unit)? = null
) {

    fun addChipItemList(
        chipItemList: List<Any>,
        selectedChipItemList: List<Any>? = null
    ) {
        chipGroup.removeAllViews()
        chipItemList.forEach { data ->
            getChipText(data)?.let { chipText ->
                val binding =
                    CustomLayoutTagviewComponentBinding.inflate(LayoutInflater.from(context))
                val chip: Chip = binding.root
                chip.chipBackgroundColor =
                    getColorStateList(
                        context.getColor(R.color.medium_blue),
                        context.getColor(R.color.white)
                    )
                chip.tag = data
                chip.text = chipText
                chip.setChipBackgroundColorResource(R.color.diagnosis_confirmation_selector)
                chip.chipStrokeWidth = 3f
                chip.setTextColor(
                    getColorStateList(
                        context.getColor(R.color.white),
                        context.getColor(R.color.navy_blue)
                    )
                )
                chip.chipStrokeColor = getColorStateList(
                    context.getColor(R.color.medium_blue),
                    context.getColor(R.color.mild_gray)
                )
                selectedChipItemList?.let { selectedChipItemList ->
                    val dataValue = getChipText(data)
                    dataValue?.let { chipItem ->
                        val isAlreadySelected = selectedChipItemList.contains(chipItem)
                        if (isAlreadySelected) {
                            chip.isChecked = true
                        }
                    }
                }
                chip.setOnCheckedChangeListener { btn, isChecked ->
                    callBack?.invoke(chipGroup.checkedChipIds.isNullOrEmpty())
                    if (isChecked) {
                        chip.typeface = ResourcesCompat.getFont(context, R.font.inter_bold)
                        chip.chipStrokeWidth = 0f
                    } else {
                        chip.typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
                        chip.chipStrokeWidth = 3f
                    }
                }
                chipGroup.addView(binding.root)
            }
        }
    }

    private fun getChipText(data: Any): String? {
        if (data is ComorbidityEntity) {
            return data.comorbidity
        } else if (data is ComplicationEntity) {
            return data.complication
        } else if (data is CurrentMedicationEntity) {
            return data.medication_name
        } else if (data is PhysicalExaminationEntity) {
            return data.name
        }else if (data is ComplaintsEntity){
            return data.name
        } else if (data is String) {
            return  data
        }
        return null
    }

    private fun getColorStateList(
        selectedColor: Int,
        unSelectedColor: Int
    ): ColorStateList {
        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked),
            intArrayOf(android.R.attr.state_selected),
            intArrayOf(-android.R.attr.state_selected),
        )

        val colors = intArrayOf(
            selectedColor,
            unSelectedColor,
            selectedColor,
            unSelectedColor
        )
        return ColorStateList(states, colors)
    }

    fun getSelectedTags(): List<Any> {
        val tags = arrayListOf<Any>()
        for (chipId in chipGroup.checkedChipIds) {
            val chip = chipGroup.findViewById<Chip>(chipId)
            tags.add(chip.tag)
        }
        return tags
    }

    fun clearSelection() {
        chipGroup.clearCheck()
    }

}