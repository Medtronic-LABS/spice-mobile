package com.mdtlabs.ncd.formgeneration.listener

interface FormEventListener {
    fun onFormSubmit(resultHashMap: HashMap<String, Any>)
    fun fieldAction(id: String)
    fun onBPInstructionClicked(informationList: ArrayList<String>)
}