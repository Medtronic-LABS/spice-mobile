package com.medtroniclabs.spice.ui.medicalreview.fragment

import android.content.Context
import android.view.View
import android.widget.TextView
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils

class AssessmentMarkerView(
    context: Context?,
    layoutResource: Int,
    val systolicXYValues: ArrayList<Entry>?,
    val diastolicXYValues: ArrayList<Entry>?,
    val dateValues: ArrayList<Triple<Int, String, Boolean>>?,
    val isBPSummary: Boolean
) :
    MarkerView(context, layoutResource) {
    var tvSystolic: TextView = findViewById(R.id.tvSystolic)
    var tvDiastolic: TextView = findViewById(R.id.tvDiastolic)
    var tvPulse: TextView = findViewById(R.id.tvPulse)

    override fun refreshContent(e: Entry?, highlight: Highlight?) {
        e?.let {
            val decimalFormat = CommonUtils.getDecimalFormat("###.#")
            val systolicValue = systolicXYValues?.filter { e.x == it.x }
            if (systolicValue != null && systolicValue.isNotEmpty()) {
                val title = if (isBPSummary) "Sys" else "RBS"
                tvSystolic.text = "$title: ${decimalFormat.format(systolicValue[0].y)}"
            }
            val diastolicValue = diastolicXYValues?.filter { e.x == it.x }
            if (diastolicValue != null && diastolicValue.isNotEmpty()) {
                val title = if (isBPSummary) "Dia" else "FBS"
                tvDiastolic.text = "$title: ${decimalFormat.format(diastolicValue[0].y)}"
            }
            val dateValue = dateValues?.filter { e.x == it.first.toFloat() }
            if (dateValue != null && dateValue.isNotEmpty()) {
                val selectedItem = dateValue[0]
                tvPulse.text = "${selectedItem.second}"
                if (!isBPSummary) {
                    if (selectedItem.third) {
                        tvSystolic.visibility = View.GONE
                        tvDiastolic.visibility = View.VISIBLE
                    } else {
                        tvDiastolic.visibility = View.GONE
                        tvSystolic.visibility = View.VISIBLE
                    }
                }
            }
        }
        super.refreshContent(e, highlight)
    }
}
