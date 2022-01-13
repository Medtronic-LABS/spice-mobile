package com.mdtlabs.ncd.ui.screening.model

data class SiteDetails(
    var category: String = "",
    var category_type: String? = null,
    var site_name: String = "",
    var site_id: String? = null,
    var tenant_id: String? = null,
    var category_display_type: String? = null,
    )