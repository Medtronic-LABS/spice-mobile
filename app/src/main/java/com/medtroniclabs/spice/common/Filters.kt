package com.medtroniclabs.spice.common

import com.medtroniclabs.spice.data.model.FilterModel

object Filters {
    private var filter: FilterModel? = null
    fun getFilters(): FilterModel? {
        if (filter == null)
            filter = FilterModel()
        return filter
    }

    fun resetFilter() {
        filter = null
    }
}