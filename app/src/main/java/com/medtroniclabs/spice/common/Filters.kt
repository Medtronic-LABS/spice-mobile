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
            if (filter.cvdRiskLevel != null)
                count++
            if (filter.isRedRiskPatient == true)
                count++
            if (filter.medicalReviewDate != null)
                count++
            if (filter.patientStatus != null)
                count++
            if (filter.assessmentDate != null)
                count++
        }
        return count
    }
}