package org.medtroniclabs.uhis.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.viewbinding.ViewBinding
import kotlin.properties.ReadWriteProperty

abstract class BaseDialogFragment<VB : ViewBinding> : DialogFragment() {
    private val viewLifecycleReferenceStore = ViewLifecycleReferenceStore()

    protected val baseViewModel: BaseViewModel by activityViewModels()

    protected var binding: VB by viewBinding()

    /** Inflate this fragment's binding. Called once per view lifecycle from [onCreateView]. */
    protected abstract fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): VB

    final override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = inflateBinding(inflater, container)
        return binding.root
    }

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
