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
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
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
                createSummaryLayout(it.title, resultMap[it.id],it.id)
            }
        }
        val view = parentLayout.findViewWithTag<ConstraintLayout>(DefinedParams.other_insurance)
        if (resultMap.containsKey(DefinedParams.insurance_type)){
            val value = resultMap[DefinedParams.insurance_type]
            if (value is String) {
                view?.let {
                    if (value.equals(DefinedParams.OtherValue,true)){
                        it.visibility = View.VISIBLE
                    }else{
                        it.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun createSummaryLayout(title: String, any: Any?, id: String) {
        val binding = SummaryLayoutBinding.inflate(LayoutInflater.from(context))
        binding.tvKey.text = title
        if (any is String && any.isNotBlank()) {
            binding.tvValue.text = any
        } else if (any is Boolean) {
            binding.tvValue.text = if(any) context.getString(R.string.yes) else context.getString(R.string.no)
        } else {
            binding.tvValue.text = getString(R.string.separator_hyphen)
        }
        binding.root.tag = id
        addFamilyView(binding.root)
    }

    private fun addFamilyView(root: View) {
        val view = parentLayout.findViewWithTag<LinearLayout>(context.getString(R.string.patient_details))
        if (view != null) {
            view.addView(root)
        } else {
            parentLayout.addView(root)
        }
    }


    private fun createCardViewFamily() {
        val binding = CardLayoutBinding.inflate(LayoutInflater.from(context))
        binding.cardTitle.text = context.getString(R.string.patient_details)
        binding.llFamilyRoot.tag = context.getString(R.string.patient_details)
        parentLayout.addView(binding.root)
    }

}