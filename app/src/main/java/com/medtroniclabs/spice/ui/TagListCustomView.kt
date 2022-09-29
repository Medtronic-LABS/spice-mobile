package com.medtroniclabs.spice.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.MedicalReviewConstant.enabled
import com.medtroniclabs.spice.common.MedicalReviewConstant.otherTypeText
import com.medtroniclabs.spice.databinding.CustomLayoutTagviewComponentBinding
import com.medtroniclabs.spice.databinding.OtherChipLayoutBinding
import com.medtroniclabs.spice.db.tables.*
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams.Diabetes
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams.Hypertension
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils.diagnosisEnableDisable


class TagListCustomView(
    val context: Context,
    private val chipGroup: ChipGroup,
    val otherCallBack: ((name: String, isChecked: Boolean) -> Unit)? = null,
    val callBack: ((isEmpty: Boolean) -> Unit)? = null
) {

    fun addChipItemList(
        chipItemList: List<Any>,
        selectedChipItemList: List<Any>? = null,
        diagnosisMap: HashMap<String, MutableList<String>>? = null
    ) {
        chipGroup.removeAllViews()
        chipItemList.forEach { data ->
            getChipText(data)?.let { chipText ->
                val chip: Chip
                if (!chipText.startsWith(otherTypeText, ignoreCase = true)) {
                    val binding =
                        CustomLayoutTagviewComponentBinding.inflate(LayoutInflater.from(context))
                    chip = binding.root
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

                    chip.setOnCheckedChangeListener { btn, isChecked ->
                        if (otherCallBack != null)
                            otherCallBack.invoke(chipText, isChecked)
                        else
                            callBack?.invoke(chipGroup.checkedChipIds.isEmpty())
                        if (isChecked) {
                            diagnosisMap?.let {
                                diagnosisEnableDisable(
                                    diagnosisMap,
                                    chipGroup,
                                    chip.text.toString(),
                                    arrayListOf(Diabetes, Hypertension)
                                )
                            }
                            chip.typeface = ResourcesCompat.getFont(context, R.font.inter_bold)
                            chip.chipStrokeWidth = 0f
                        } else {
                            chip.typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
                            chip.chipStrokeWidth = 3f
                        }
                        if(chip.text.toString().equals(context.getString(R.string.none), ignoreCase = true)) {
                            if(isChecked)
                                onNoneSelected()
                        }
                        else if(isChecked)
                            resetNone()
                    }

                    chipGroup.addView(binding.root)

                    selectedChipItemList?.let { selectedChipItemList ->
                        val dataValue = getChipText(data)
                        dataValue?.let { chipItem ->
                            val isAlreadySelected = selectedChipItemList.contains(chipItem)
                            if (isAlreadySelected) {
                                chip.isChecked = true
                            }
                        }
                    }
                } else {
                    val binding = OtherChipLayoutBinding.inflate(LayoutInflater.from(context))
                    binding.root.tag = otherTypeText
                    binding.tvOther.text = chipText
                    binding.tvOther.tag = data
                    binding.tvOther.safeClickListener {
                        if (binding.tagView.tag == null) {
                            binding.tagView.tag = enabled
                            binding.tvOther.typeface =
                                ResourcesCompat.getFont(context, R.font.inter_bold)
                            binding.tvOther.background =
                                ContextCompat.getDrawable(context, R.drawable.other_button_enabled)
                            binding.tvOther.setTextColor(
                                ContextCompat.getColor(
                                    context,
                                    R.color.white
                                )
                            )
                            resetNone()
                        } else {
                            binding.tagView.tag = null
                            binding.tvOther.typeface =
                                ResourcesCompat.getFont(context, R.font.inter_regular)
                            binding.tvOther.background =
                                ContextCompat.getDrawable(context, R.drawable.other_view_background)
                            binding.tvOther.setTextColor(
                                ContextCompat.getColor(
                                    context,
                                    R.color.primary_medium_blue
                                )
                            )
                        }
                        if (otherCallBack != null)
                            otherCallBack.invoke(chipText, binding.tagView.tag != null)
                        else
                            callBack?.invoke(chipGroup.checkedChipIds.isEmpty())
                    }

                    chipGroup.addView(binding.root)
                    selectedChipItemList?.let { selectedChipItemList ->
                            val isAlreadySelected = selectedChipItemList.contains(context.getString(R.string.others))
                            if (isAlreadySelected) {
                                binding.tvOther.performClick()
                            }
                    }
                }
            }
        }
    }

    private fun getChipText(data: Any): String? {
        when (data) {
            is ComorbidityEntity -> {
                return data.comorbidity
            }
            is ComplicationEntity -> {
                return data.complication
            }
            is CurrentMedicationEntity -> {
                return data.medication_name
            }
            is PhysicalExaminationEntity -> {
                return data.name
            }
            is ComplaintsEntity -> {
                return data.name
            }
            is NutritionLifeStyle -> {
                return data.name
            }
            is String -> {
                return data
            }
            else -> return null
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

    fun getSelectedTags(): List<Any> {
        val tags = arrayListOf<Any>()
        for (chipId in 0..chipGroup.childCount) {
            chipGroup.getChildAt(chipId)?.let {
                if (it is Chip && it.isChecked) {
                    tags.add(it.tag)
                }
            }
        }
        chipGroup.findViewWithTag<LinearLayout>(otherTypeText)?.let { layout ->
            layout.getChildAt(1)?.tag?.let {
                layout.getChildAt(0)?.tag?.let { tag ->
                    tags.add(tag)
                }
            }
        }
        return tags
    }

    private fun resetNone() {
        for (chipId in chipGroup.checkedChipIds) {
            val chip = chipGroup.findViewById<Chip>(chipId)
            if (chip != null && chip.text.toString().equals(context.getString(R.string.none), true) && chip.isChecked) {
                chip.isChecked = false
                break
            }
        }
    }

    fun clearSelection() {
        chipGroup.clearCheck()
    }

    private fun onNoneSelected() {
        for (chipId in chipGroup.checkedChipIds) {
            chipGroup.findViewById<Chip>(chipId)?.let { chip ->
                if (!chip.text.toString().equals(context.getString(R.string.none), true)) {
                    chip.isChecked = false
                }
            }
        }
        chipGroup.findViewWithTag<LinearLayout>(otherTypeText)?.let { chipLayout ->
            chipLayout.getChildAt(1)?.tag?.let {
                chipLayout.getChildAt(0)?.let { view ->
                    (view as AppCompatTextView).performClick()
                }
            }
        }
    }
}