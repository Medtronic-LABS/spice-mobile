package org.medtroniclabs.uhis.ui

import androidx.fragment.app.activityViewModels
import androidx.viewbinding.ViewBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlin.properties.ReadWriteProperty

abstract class BaseBottomSheetDialogFragment : BottomSheetDialogFragment() {
    private val viewLifecycleReferenceStore = ViewLifecycleReferenceStore()

    protected val baseViewModel: BaseViewModel by activityViewModels()

    /**
     * Screen-identifying analytics constant for this bottom sheet, logged automatically on [onResume].
     * Return null (with a comment explaining why) if this screen should not report a journey.
     */
    abstract fun getUserJourney(): String?

    override fun onResume() {
        super.onResume()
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
