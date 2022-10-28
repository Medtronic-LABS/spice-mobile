package com.medtroniclabs.spice.ui.medicalreview.fragment

import android.content.Context
import android.view.View
import android.widget.TextView
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import java.text.DecimalFormat

class AssessmentMarkerView(
    context: Context?,
    layoutResource: Int,
    val systolicXYValues: ArrayList<Entry>?,
    val diastolicXYValues: ArrayList<Entry>?,
    val dateValues: ArrayList<Triple<Int, String, Boolean>>?,
    val isBPSummary: Boolean,
    val unitValue: ArrayList<Pair<Int, String?>>?
) :
    MarkerView(context, layoutResource) {
    var tvSystolic: TextView = findViewById(R.id.tvSystolic)
    var tvDiastolic: TextView = findViewById(R.id.tvDiastolic)
    var tvPulse: TextView = findViewById(R.id.tvPulse)

    override fun refreshContent(e: Entry?, highlight: Highlight?) {
        e?.let {
            val decimalFormat = CommonUtils.getDecimalFormat("###.##")
            val unitSuffix = getUnitSuffix(unitValue?.filter { e.x == it.first.toFloat() })

            setSystolicValue(it, decimalFormat, unitSuffix)

            setDiastolicValue(it, decimalFormat, unitSuffix)

            setDateValues(it)
        }
        super.refreshContent(e, highlight)
    }

    private fun setSystolicValue(entry: Entry, decimalFormat: DecimalFormat, unitSuffix: String?) {
        val systolicValue = systolicXYValues?.filter { entry.x == it.x }
        if (systolicValue != null && systolicValue.isNotEmpty()) {
            val title = if (isBPSummary) "Sys" else "RBS"
            tvSystolic.text =
                "$title: ${decimalFormat.format(systolicValue[0].y)} ${unitSuffix ?: ""}"
        }
    }

    private fun setDiastolicValue(entry: Entry, decimalFormat: DecimalFormat, unitSuffix: String?) {
        val diastolicValue = diastolicXYValues?.filter { entry.x == it.x }
        if (diastolicValue != null && diastolicValue.isNotEmpty()) {
            val title = if (isBPSummary) "Dia" else "FBS"
            tvDiastolic.text =
                "$title: ${decimalFormat.format(diastolicValue[0].y)} ${unitSuffix ?: ""}"
        }
    }

    private fun setDateValues(entry: Entry) {
        val dateValue = dateValues?.filter { entry.x == it.first.toFloat() }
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

    private fun getUnitSuffix(filter: List<Pair<Int, String?>>?): String? {
        if (filter != null && filter.isNotEmpty()) {
            return filter[0].second
        }
        return ""
    }
}
