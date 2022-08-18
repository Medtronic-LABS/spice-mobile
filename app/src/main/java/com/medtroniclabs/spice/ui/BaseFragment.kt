package com.medtroniclabs.spice.ui

import android.os.Bundle
import androidx.fragment.app.Fragment
import com.google.firebase.analytics.FirebaseAnalytics
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
open class BaseFragment : Fragment() {

    @Inject
    lateinit var firebaseAnalytics: FirebaseAnalytics

    fun showLoading() {
        (requireActivity() as BaseActivity).showLoading()
    }

    fun hideLoading() {
        (requireActivity() as BaseActivity).hideLoading()
    }

    fun showToolbar(
        title: String? = null,
        isBackVisible: Boolean = false,
        isToolbarVisible: Boolean = false,
        centerTitle: Boolean? = true
    ) {
        (requireActivity() as BaseActivity).setToolBarOptions(
            isToolbarVisible = isToolbarVisible,
            title = title,
            centerTitle = centerTitle,
            isBackVisible = isBackVisible
        )
    }

    fun setTitle(title: String) {
        (requireActivity() as BaseActivity).setTitle(title = title)
    }

    fun hideHomeIcon(status: Boolean) {
        (requireActivity() as BaseActivity).hideHomeButton(status)
    }

    fun showAlertWith(
        message: String,
        isPositiveButtonNeed: Boolean = false,
        positiveButtonName: String = getString(R.string.ok),
        isNegativeButtonNeed: Boolean = false,
        negativeButtonName: String = getString(R.string.cancel),
        callback: ((isPositiveResult: Boolean) -> Unit)
    ) {
        (requireActivity() as BaseActivity).showAlertWith(
            message,
            isPositiveButtonNeed,
            positiveButtonName,
            isNegativeButtonNeed,
            negativeButtonName,
            callback
        )
    }

    fun logFirebaseEvent(eventName: FirebaseEventConstants, bundle: Bundle? = null) {
        if (activity is BaseActivity)
            (activity as BaseActivity).logFirebaseEvent(eventName, bundle)
    }
}