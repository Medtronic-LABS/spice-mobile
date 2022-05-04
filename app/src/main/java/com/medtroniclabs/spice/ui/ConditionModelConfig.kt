package com.medtroniclabs.spice.ui

sealed class ConditionModelConfig {
    object VISIBILITY : ConditionModelConfig()
    object ENABLED : ConditionModelConfig()
}
