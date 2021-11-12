package com.mdtlabs.ncd.ui.screening.listener

import com.mdtlabs.ncd.db.tables.SiteEntity

interface SiteChangeListener {
    fun onSiteChange(siteEntity: SiteEntity)
}