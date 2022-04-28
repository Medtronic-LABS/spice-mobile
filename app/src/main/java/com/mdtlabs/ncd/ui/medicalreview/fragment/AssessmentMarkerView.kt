package com.mdtlabs.ncd.ui.medicalreview.fragment

import android.content.Context
import android.widget.TextView
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.mdtlabs.ncd.R

class AssessmentMarkerView(
    context: Context?,
    layoutResource: Int,
    val systolicXYValues: ArrayList<Entry>?,
    val diastolicXYValues: ArrayList<Entry>?,
    val dateValues: ArrayList<String>?,
    val isBPSummary: Boolean
) :
    MarkerView(context, layoutResource) {
    var tvSystolic: TextView = findViewById(R.id.tvSystolic)
    var tvDiastolic: TextView = findViewById(R.id.tvDiastolic)
    var tvPulse: TextView = findViewById(R.id.tvPulse)

    override fun refreshContent(e: Entry?, highlight: Highlight?) {
        e?.let {
            val systolicValue = systolicXYValues?.filter { e.x == it.x }
            if (systolicValue != null && systolicValue.isNotEmpty()) {
                val title = if (isBPSummary) "Systolic" else "RBS"
                tvSystolic.text = "$title: ${systolicValue[0].y}"
            }
            val diastolicValue = diastolicXYValues?.filter { e.x == it.x }
            if (diastolicValue != null && diastolicValue.isNotEmpty()) {
                val title = if (isBPSummary) "Diastolic" else "FBS"
                tvDiastolic.text = "$title: ${diastolicValue[0].y}"
            }
            dateValues?.let {
                if (it.isNotEmpty()) {
                    tvPulse.text = dateValues[0]
                }
            }
        }
        super.refreshContent(e, highlight)
    }
}
