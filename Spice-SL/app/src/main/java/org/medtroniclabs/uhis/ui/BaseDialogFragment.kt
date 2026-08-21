package org.medtroniclabs.uhis.ui

import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels

abstract class BaseDialogFragment : DialogFragment() {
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

    fun setUserJourney(userJourney: String) {
        baseViewModel.setUserJourney(userJourney)
    }
}
