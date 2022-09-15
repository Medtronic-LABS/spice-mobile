package com.medtroniclabs.spice.common

import com.medtroniclabs.spice.data.model.FilterModel

object Filters {
    private var filter: FilterModel? = null
    var sort: HashMap<String, Any>? = null
    fun getFilters(): FilterModel? {
        if (filter == null)
            filter = FilterModel()
        return filter
    }

    fun resetFilter() {
        filter = null
    }

    fun reset() {
        resetFilter()
        sort = null
    }

    fun countSort() : Int {
        return sort?.size ?: 0
    }

    fun countFilter() : Int {
        var count = 0
        getFilters()?.let { filter ->
            if (filter.cvd_risk_level != null)
                count++
            if (filter.is_red_risk_patient == true)
                count++
            if (filter.medical_review_date != null)
                count++
            if (filter.patient_status != null)
                count++
            if (filter.assessment_date != null)
                count++
        }
        return count
    }
}