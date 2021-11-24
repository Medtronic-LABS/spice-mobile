package com.mdtlabs.ncd.formgeneration.model

import android.text.BoringLayout

data class FormLayout(
    override val viewType: String,
    override val id: String,
    override val title: String,
    var family: String? = null,
    var visibility: String?,
    var prefixText: String? = null,
    var isMandatory: Boolean = false,
    var maxLength: Int? = null,
    var blockedCharacterSet: String? = null,
    var inputType: Int? = null,
    var orientation: Int? = null,
    var errorMessage: String? = null,
    var disableFutureDate: Boolean? = null,
    var minDate: Long? = null,
    var maxDate: Long? = null,
    var optionsList: ArrayList<Map<String, Any>>?,
    var isEnabled: Boolean? = null,
    var defaultValue: String? = null,
    var condition: ArrayList<ConditionalModel>? = null,
    var action: String? = null,
    var hint: String? = null,
    var isNeedAction: Boolean = false,
    var actionTitle: String? = null,
    var instructions: ArrayList<String>? = null
) : BaseViewParams
