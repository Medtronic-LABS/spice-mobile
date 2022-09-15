package com.medtroniclabs.spice.formgeneration

import android.content.Context
import android.content.ContextWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.constraintlayout.widget.ConstraintLayout
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.databinding.CardLayoutBinding
import com.medtroniclabs.spice.databinding.SummaryLayoutBinding
import com.medtroniclabs.spice.formgeneration.model.FormLayout

class FormResultViewer(
    private val context: Context,
    private val parentLayout: LinearLayout
) : ContextWrapper(context) {

    fun populateResultViews(serverData: List<FormLayout>, resultMap: HashMap<String, Any>) {
        parentLayout.removeAllViews()
        createCardViewFamily()
        serverData.forEach {
            if (it.isEditable && resultMap.containsKey(it.id)) {
                createSummaryLayout(it.title, resultMap[it.id])
            }
        }
    }

    private fun createSummaryLayout(title: String, any: Any?) {
        val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
        binding.tvKey.text = title
        if (any is String && any.isNotBlank()) {
            binding.tvValue.text = any
        } else if (any is Boolean) {
            binding.tvValue.text = if(any) context.getString(R.string.yes) else context.getString(R.string.no)
        } else {
            binding.tvValue.text = getString(R.string.separator_hyphen)
        }
        addFamilyView(binding.root)
    }

    private fun addFamilyView(root: View) {
        val view = parentLayout.findViewWithTag<LinearLayout>(context.getString(R.string.patient_detail))
        if (view != null) {
            view.addView(root)
        } else {
            parentLayout.addView(root)
        }
    }


    private fun createCardViewFamily() {
        val binding = CardLayoutBinding.inflate(LayoutInflater.from(context))
        binding.cardTitle.text = context.getString(R.string.patient_detail)
        binding.llFamilyRoot.tag = context.getString(R.string.patient_detail)
        parentLayout.addView(binding.root)
    }

}