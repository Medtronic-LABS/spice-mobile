package com.mdtlabs.ncd.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import com.google.android.material.chip.ChipGroup
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.CustomLayoutTagviewComponentBinding


class TagListCustomView(val context: Context, private val chipGroup: ChipGroup) {

    fun addChipItemList(chipItemList: ArrayList<String>) {
        chipGroup.removeAllViews()
        chipItemList.forEach { chipText ->
            val binding = CustomLayoutTagviewComponentBinding.inflate(LayoutInflater.from(context))
            binding.root.chipBackgroundColor =
                getColorStateList(
                    context.getColor(R.color.medium_blue),
                    context.getColor(R.color.white)
                )
            binding.root.text = chipText
            binding.root.setTextColor(
                getColorStateList(
                    context.getColor(R.color.white),
                    context.getColor(R.color.navy_blue)
                )
            )
            binding.root.chipStrokeColor = getColorStateList(
                context.getColor(R.color.medium_blue),
                context.getColor(R.color.mild_gray)
            )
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

}