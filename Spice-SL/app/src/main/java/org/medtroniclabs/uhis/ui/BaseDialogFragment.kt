package org.medtroniclabs.uhis.ui

import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.viewbinding.ViewBinding
import kotlin.properties.ReadWriteProperty

abstract class BaseDialogFragment : DialogFragment() {
    private val viewLifecycleReferenceStore = ViewLifecycleReferenceStore()

    protected val baseViewModel: BaseViewModel by activityViewModels()

    /**
     * Screen-identifying analytics constant for this Dialog, logged automatically on [onStart].
     * Return null (with a comment explaining why) if this screen should not report a journey.
     */
    abstract fun getUserJourney(): String?

    override fun onStart() {
        super.onStart()
        getUserJourney()?.let { baseViewModel.setUserJourney(it) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        viewLifecycleReferenceStore.clear()
    }

    protected fun <T : ViewBinding> viewBinding(): ReadWriteProperty<Any?, T> = viewLifecycleReferenceStore.create()

    protected fun <T : Any> viewReference(): ReadWriteProperty<Any?, T> = viewLifecycleReferenceStore.create()

    fun setUserJourney(userJourney: String) {
        baseViewModel.setUserJourney(userJourney)
    }
}
