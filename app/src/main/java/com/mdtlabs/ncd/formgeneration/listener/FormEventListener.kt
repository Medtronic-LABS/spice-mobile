package com.mdtlabs.ncd.formgeneration.listener

interface FormEventListener {
    fun onFormSubmit(resultHashMap: HashMap<String, Any>)
    fun fieldAction(id: String, value: Any)
    fun onBPInstructionClicked(informationList: ArrayList<String>)
}