package com.mdtlabs.ncd.formgeneration.listener

import com.mdtlabs.ncd.formgeneration.model.FormLayout

interface FormEventListener {
    fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout>?)
    fun fieldAction(id: String, value: Any)
    fun onBPInstructionClicked(informationList: ArrayList<String>)
}