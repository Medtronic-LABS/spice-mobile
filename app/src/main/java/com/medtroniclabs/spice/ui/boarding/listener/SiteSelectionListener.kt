package com.medtroniclabs.spice.ui.boarding.listener

import com.medtroniclabs.spice.db.tables.SiteEntity

interface SiteSelectionListener {
    fun onSiteSelected(siteEntity: SiteEntity)
    fun onCancelButtonSelected()
}