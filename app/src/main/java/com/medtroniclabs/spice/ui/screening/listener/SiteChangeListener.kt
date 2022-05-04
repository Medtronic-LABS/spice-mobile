package com.medtroniclabs.spice.ui.screening.listener

import com.medtroniclabs.spice.db.tables.SiteEntity

interface SiteChangeListener {
    fun onSiteChange(siteEntity: SiteEntity)
}