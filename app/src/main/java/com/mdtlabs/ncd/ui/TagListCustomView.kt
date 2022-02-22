package com.mdtlabs.ncd.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.CustomLayoutTagviewComponentBinding


class TagListCustomView(
    val context: Context,
    private val chipGroup: ChipGroup,
    val callBack: ((isEmptyCheck:Boolean) -> Unit)? = null
) {

    fun addChipItemList(chipItemList: ArrayList<String>) {
        chipGroup.removeAllViews()
        chipItemList.forEach { chipText ->
            val binding = CustomLayoutTagviewComponentBinding.inflate(LayoutInflater.from(context))
            val chip: Chip = binding.root
            chip.chipBackgroundColor =
                getColorStateList(
                    context.getColor(R.color.medium_blue),
                    context.getColor(R.color.white)
                )
            chip.text = chipText

            chip.setChipBackgroundColorResource(R.color.diagnosis_confirmation_selector)
            chip.chipStrokeWidth = 1f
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
            chip.setOnCheckedChangeListener{ btn, isChecked ->
                callBack?.invoke(chipGroup.checkedChipIds.isNullOrEmpty())
                if (isChecked) {
                    chip.typeface = ResourcesCompat.getFont(context, R.font.inter_bold)
                    chip.chipStrokeWidth = 0f
                } else {
                    chip.typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
                    chip.chipStrokeWidth = 1f
                }

            }
            chipGroup.addView(binding.root)
        }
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

    fun getSelectedItemList(): MutableList<Int> {
        return chipGroup.checkedChipIds
    }

    fun getSelectedTags(): List<String> {
        val tags = arrayListOf<String>()
        for (chipId in chipGroup.checkedChipIds) {
            val chip = chipGroup.findViewById<Chip>(chipId)
            tags.add(chip.text.toString())
        }
        return tags
    }

    fun clearSelection() {
        chipGroup.clearCheck()
    }

}