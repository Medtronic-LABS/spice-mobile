package com.mdtlabs.ncd.data.model


data class RiskClassificationModel(
    var age:String,
    var smoker:Boolean,
    var gender:String,
    var riskfactors:ArrayList<RiskFactorModel>
)
