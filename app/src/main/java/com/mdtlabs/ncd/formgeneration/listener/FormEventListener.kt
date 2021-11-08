package com.mdtlabs.ncd.formgeneration.listener

interface FormEventListener {
    fun onFormSubmit(resultHashMap: HashMap<String, Any>)
}