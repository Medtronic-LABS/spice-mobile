package com.mdtlabs.ncd.ui.boarding.listener

import com.mdtlabs.ncd.db.tables.SiteEntity

interface SiteSelectionListener {
    fun onSiteSelected(siteEntity: SiteEntity)
    fun onCancelButtonSelected()
}