package org.medtroniclabs.uhis.ui

import androidx.fragment.app.activityViewModels
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

abstract class BaseBottomSheetDialogFragment : BottomSheetDialogFragment() {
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

    fun setUserJourney(userJourney: String) {
        baseViewModel.setUserJourney(userJourney)
    }
}
