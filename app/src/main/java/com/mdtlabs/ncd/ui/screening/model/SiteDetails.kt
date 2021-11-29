package com.mdtlabs.ncd.ui.screening.model

data class SiteDetails(
    var category: String = "",
    var categoryType: String? = null,
    var siteName: String = "",
    var siteID: String? = null,
    var tenant_Id: String? = null
)