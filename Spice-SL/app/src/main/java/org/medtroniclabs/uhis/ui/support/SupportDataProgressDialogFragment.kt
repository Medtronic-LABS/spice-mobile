package org.medtroniclabs.uhis.ui.support

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.activityViewModels
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.collectOnLifecycle
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.databinding.DialogSupportDataProgressBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.ui.BaseDialogFragment

/**
 * Progress for a support request: indeterminate while the app data is prepared, then the upload
 * percent, or indeterminate throughout when no app data is included. Only its Cancel button, which
 * stops the request, or the result closes it. The host activity shows and dismisses it from
 * [SupportDataViewModel.state].
 */
class SupportDataProgressDialogFragment : BaseDialogFragment<DialogSupportDataProgressBinding>() {
    private val viewModel: SupportDataViewModel by activityViewModels()

    companion object {
        const val TAG = "SupportDataProgressDialogFragment"

        fun newInstance(): SupportDataProgressDialogFragment = SupportDataProgressDialogFragment()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): DialogSupportDataProgressBinding {
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return DialogSupportDataProgressBinding.inflate(inflater, container, false)
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnCancel.safeClickListener { viewModel.discard() }
        viewModel.state.collectOnLifecycle(viewLifecycleOwner) { showState(it) }
    }

    private fun showState(state: SupportDataState) {
        // Closing: keep the last text rather than flashing "Preparing".
        if (state !is SupportDataState.Preparing && state !is SupportDataState.Uploading) return
        val percent = (state as? SupportDataState.Uploading)?.percent
        binding.tvStatus.text = when {
            percent != null -> getString(R.string.sending_app_data, percent)
            state is SupportDataState.Uploading -> getString(R.string.sending_support_request)
            else -> getString(R.string.preparing_app_data)
        }
        binding.progressIndicator.isIndeterminate = percent == null
        percent?.let { binding.progressIndicator.setProgressCompat(it, true) }
    }

    override fun onStart() {
        super.onStart()
        val width = if (CommonUtils.checkIsTablet(requireContext())) {
            WindowManager.LayoutParams.WRAP_CONTENT
        } else {
            WindowManager.LayoutParams.MATCH_PARENT
        }
        dialog?.window?.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
    }

    // Part of the Support flow, whose journey the Support dialog already reports.
    override fun getUserJourney(): String? = null
}
