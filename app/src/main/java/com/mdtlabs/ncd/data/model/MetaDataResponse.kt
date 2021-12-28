package com.mdtlabs.ncd.data.model

data class MetaDataResponse(
    val country: CountryResponse,
    val county: ArrayList<CountyResponse>,
    val sites: ArrayList<SiteResponse>,
    val screening: FormResponse,
    val enrollement:FormResponse,
    val account_sites: ArrayList<SiteResponse>,
    val menus: ArrayList<ActivityObject>,
    val cvd_risk_algorithm: RiskFactorResponse
)