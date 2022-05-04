package com.medtroniclabs.spice.data.model


data class RiskClassificationModel(
    var age:String,
    var is_smoker:Boolean,
    var gender:String,
    var risk_factors:ArrayList<RiskFactorModel>
)
