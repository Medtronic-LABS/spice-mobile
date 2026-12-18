package org.medtroniclabs.uhis.ui.dialog

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.activityViewModels
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.databinding.NcdDialogSupportFragmentBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.ui.BaseDialogFragment
import org.medtroniclabs.uhis.ui.landing.LandingActivity
import org.medtroniclabs.uhis.ui.landing.viewmodel.LandingViewModel

interface NCDSupportDialogListener {
    /**
     * Called with the health worker's [message]. [includeAppData] is whether "Include app data"
     * was checked; it is false when the dialog did not offer the checkbox.
     */
    fun onSubmitClicked(
        message: String?,
        includeAppData: Boolean,
    )
}

class NCDSupportDialogFragment : BaseDialogFragment<NcdDialogSupportFragmentBinding>(), View.OnClickListener {
    private var listener: NCDSupportDialogListener? = null
    private val viewModel: LandingViewModel by activityViewModels()
    private val isSendAppDataEnabled by lazy { CommonUtils.isSendAppDataToSupportEnabled() }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        listener = (context as LandingActivity)
    }

    companion object {
        const val TAG = "NCDSupportDialogFragment"

        fun newInstance(): NCDSupportDialogFragment = NCDSupportDialogFragment()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): NcdDialogSupportFragmentBinding {
        binding = NcdDialogSupportFragmentBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        initUI()
    }

    private fun initUI() {
        binding.appDataGroup.isVisible = isSendAppDataEnabled
        if (isSendAppDataEnabled) {
            binding.btnSubmit.text = getString(R.string.send)
        }
        binding.labelHeader.ivClose.safeClickListener(this)
        binding.btnSubmit.safeClickListener(this)
        binding.etSupportText.doAfterTextChanged { input ->
            input?.let {
                viewModel.enteredSupportReason =
                    if (it.trim().isNotEmpty()) it.trim().toString() else null
            }
            isEnableRefer()
        }
    }

    private fun isEnableRefer() {
        binding.btnSubmit.isEnabled = viewModel.enteredSupportReason != null
    }

    override fun onStart() {
        super.onStart()
        if (CommonUtils.checkIsTablet(requireContext())) {
            dialog?.window?.setLayout(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
            )
        } else {
            dialog?.window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        listener = null
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.labelHeader.ivClose.id -> {
                baseViewModel.setAnalyticsData(eventName = AnalyticsDefinedParams.SUPPORT_DIALOG_CLOSE)
                dismiss()
            }

            R.id.btnSubmit -> {
                val includeAppData = isSendAppDataEnabled && binding.cbIncludeAppData.isChecked
                baseViewModel.setAnalyticsData(
                    eventName = AnalyticsDefinedParams.SUPPORT_DIALOG_SUBMIT,
                    additionalParams = if (isSendAppDataEnabled) {
                        mapOf(AnalyticsDefinedParams.SUPPORT_DATA_INCLUDED to includeAppData.toString())
                    } else {
                        emptyMap()
                    },
                )
                dismiss()
                listener?.onSubmitClicked(viewModel.enteredSupportReason, includeAppData)
            }
        }
    }

    override fun getUserJourney(): String = AnalyticsDefinedParams.SUPPORT_DIALOG
}
