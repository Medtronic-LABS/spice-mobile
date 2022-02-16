package com.mdtlabs.ncd.data.model

data class MetaDataResponse(
    val sites: ArrayList<SiteResponse>,
    val screening: FormResponse,
    val enrollment: FormResponse,
    val assessment: FormResponse,
    val operating_sites: ArrayList<SiteResponse>,
    val menus: ArrayList<ActivityObject>,
    val cvd_risk_algorithm: RiskFactorResponse,
    val defaultSite: SiteResponse,
)