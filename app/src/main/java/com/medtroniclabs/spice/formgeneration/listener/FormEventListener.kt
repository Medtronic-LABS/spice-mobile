package com.medtroniclabs.spice.formgeneration.listener

import com.medtroniclabs.spice.formgeneration.model.FormLayout

interface FormEventListener {
    fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout?>? = null)
    fun fieldAction(id: String, value: Any)
    fun onBPInstructionClicked(informationList: ArrayList<String>)
    fun onRenderingComplete()
    fun loadLocalCache(id: String, localDataCache: Any, selectedParent: String? = null)
    fun onFormError()
}