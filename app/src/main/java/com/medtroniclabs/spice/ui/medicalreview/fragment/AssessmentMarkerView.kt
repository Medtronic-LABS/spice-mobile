package com.medtroniclabs.spice.ui.medicalreview.fragment

import android.content.Context
import android.view.View
import android.widget.TextView
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.highlight.Highlight
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils

class AssessmentMarkerView(
    context: Context?,
    layoutResource: Int,
    val systolicXYValues: ArrayList<Entry>?,
    val diastolicXYValues: ArrayList<Entry>?,
    val hbA1CXYValues: ArrayList<Entry>?,
    val selectedDropDown: Int,
    val dateValues: ArrayList<Triple<Int, String, String>>?,
    val isBPSummary: Boolean,
    val unitValue: ArrayList<Pair<Int, String?>>?
) :
    MarkerView(context, layoutResource) {
    var tvSystolic: TextView = findViewById(R.id.tvSystolic)
    var tvDiastolic: TextView = findViewById(R.id.tvDiastolic)
    var tvPulse: TextView = findViewById(R.id.tvPulse)
    var tvHbA1C: TextView = findViewById(R.id.tvHbA1c)

    override fun refreshContent(e: Entry?, highlight: Highlight?) {
        e?.let {
            val unitSuffix = getUnitSuffix(unitValue?.filter { e.x == it.first.toFloat() })

            setSystolicValue(it, unitSuffix)

            setDiastolicValue(it, unitSuffix)

            setHba1cValue(it, unitSuffix)

            setDateValues(it)
        }
        super.refreshContent(e, highlight)
    }

    private fun setHba1cValue(entry: Entry, unitSuffix: String?) {
        tvHbA1C.visibility = View.GONE
        val hbA1CValue = hbA1CXYValues?.filter { entry.x == it.x }
        if (hbA1CValue != null && hbA1CValue.isNotEmpty()) {
            val title = if (!isBPSummary) DefinedParams.HbA1c else {}
            tvHbA1C.text =
                "$title: ${CommonUtils.getDecimalFormattedNew(hbA1CValue[0].y)} ${unitSuffix ?: ""}"
            tvHbA1C.visibility = View.VISIBLE
        }
    }

    private fun setSystolicValue(entry: Entry, unitSuffix: String?) {
        val systolicValue = systolicXYValues?.filter { entry.x == it.x }
        val unit = if(isBPSummary) unitSuffix else null
        if (systolicValue != null && systolicValue.isNotEmpty()) {
            val title = if (isBPSummary) "Sys" else DefinedParams.RBS
            tvSystolic.text =
                "$title: ${CommonUtils.getDecimalFormattedNew(systolicValue[0].y)} ${unit ?: ""}"
        }
    }

    private fun setDiastolicValue(entry: Entry, unitSuffix: String?) {
        val diastolicValue = diastolicXYValues?.filter { entry.x == it.x }
        val unit = if(isBPSummary) unitSuffix else null
        if (diastolicValue != null && diastolicValue.isNotEmpty()) {
            val title = if (isBPSummary) "Dia" else DefinedParams.FBS
            tvDiastolic.text =
                "$title: ${CommonUtils.getDecimalFormattedNew(diastolicValue[0].y)} ${unit ?: ""}"
        }
    }

    private fun setDateValues(entry: Entry) {
        val dateValue = dateValues?.filter { entry.x == it.first.toFloat() }
        if (dateValue != null && dateValue.isNotEmpty()) {
            val selectedItem = if(selectedDropDown == 4)
                dateValue.firstOrNull { DefinedParams.HbA1c == it.third }
            else
                dateValue.firstOrNull { DefinedParams.HbA1c != it.third }

            selectedItem?.let { item ->
                tvPulse.text = "${item.second}"

                if (!isBPSummary) {
                    if (item.third == DefinedParams.FBS) {
                        tvSystolic.visibility = View.GONE
                        tvDiastolic.visibility = View.VISIBLE
                        tvHbA1C.visibility = View.GONE
                    } else if (item.third == DefinedParams.RBS) {
                        tvDiastolic.visibility = View.GONE
                        tvSystolic.visibility = View.VISIBLE
                        tvHbA1C.visibility = View.GONE
                    } else {
                        tvDiastolic.visibility = View.GONE
                        tvSystolic.visibility = View.GONE
                        tvHbA1C.visibility = View.VISIBLE
                    }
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
