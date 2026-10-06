package org.medtroniclabs.uhis.formgeneration.listener

import org.medtroniclabs.uhis.data.model.RecommendedDosageListModel
import org.medtroniclabs.uhis.formgeneration.model.FormLayout

/**
 * Empty form listener for a screen that only displays a form.
 *
 * The form still needs a listener, but these screens do not handle the callbacks.
 */
class EmptyFormEventListener : FormEventListener {
    override fun loadLocalCache(
        id: String,
        localDataCache: Any,
        selectedParent: Long?,
    ) = Unit

    override fun onPopulate(targetId: String) = Unit

    override fun onCheckBoxDialogueClicked(
        id: String,
        formLayout: FormLayout,
        resultMap: Any?,
    ) = Unit

    override fun onInstructionClicked(
        id: String,
        title: String,
        informationList: ArrayList<String>?,
        description: String?,
        dosageListModel: ArrayList<RecommendedDosageListModel>?,
    ) = Unit

    override fun onFormSubmit(
        resultMap: HashMap<String, Any>?,
        serverData: List<FormLayout>?,
    ) = Unit

    override fun onRenderingComplete() = Unit

    override fun onUpdateInstruction(
        id: String,
        selectedId: Any?,
    ) = Unit

    override fun onInformationHandling(
        id: String,
        noOfDays: Int,
        enteredDays: Int?,
        resultMap: HashMap<String, Any>?,
    ) = Unit

    override fun onAgeCheckForPregnancy() = Unit

    override fun handleMandatoryCondition(formLayout: FormLayout?) = Unit

    override fun onAgeUpdateListener(
        age: Int,
        serverData: List<FormLayout>?,
        resultHashMap: HashMap<String, Any>,
    ) = Unit

    override fun onQRScanRequested() = Unit
}
