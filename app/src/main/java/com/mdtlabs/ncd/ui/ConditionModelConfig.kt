package com.mdtlabs.ncd.ui

sealed class ConditionModelConfig {
    object VISIBILITY : ConditionModelConfig()
    object ENABLED : ConditionModelConfig()
}
