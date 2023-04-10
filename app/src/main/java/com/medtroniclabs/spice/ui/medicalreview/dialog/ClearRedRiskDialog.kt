package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.os.Build
import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.appextensions.setError
import com.medtroniclabs.spice.databinding.DialogClearRedRiskBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel

class ClearRedRiskDialog() : DialogFragment(), View.OnClickListener {

    private val viewModel: PatientDetailViewModel by activityViewModels()

    private var callback: ((isPositiveResult: Boolean) -> Unit)? = null

    constructor(
        callback: (isPositiveResult: Boolean) -> Unit
    ) : this() {
        this.callback = callback
    }

    companion object {
        const val TAG = "ClearRedRiskDialog"
        fun newInstance(callback: (isPositiveResult: Boolean) -> Unit): ClearRedRiskDialog {
            val fragment = ClearRedRiskDialog(callback)
            fragment.arguments = Bundle().apply {}
            return fragment
        }
    }

    private lateinit var binding: DialogClearRedRiskBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogClearRedRiskBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        window?.attributes?.apply {
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            gravity = Gravity.CENTER
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window?.setDecorFitsSystemWindows(false)
        }
        binding.root.setOnApplyWindowInsetsListener { _, windowInsets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val imeHeight = windowInsets.getInsets(WindowInsets.Type.ime()).bottom
                binding.root.setPadding(0, 0, 0, imeHeight)
                windowInsets.getInsets(WindowInsets.Type.ime() or WindowInsets.Type.systemGestures())
            }
            windowInsets
        }
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
        dialog?.window?.attributes?.windowAnimations = R.style.dialogEnterExitAnimation
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false
        initView()
        setObservers()
    }

    private fun setObservers() {
        viewModel.clearRedRiskResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState?.message?.let { message ->
                        (activity as BaseActivity).showErrorDialogue(
                            getString(R.string.error),
                            message,
                            false,
                        ) {}
                        viewModel.clearRedRiskResponse.setError(null)
                    }
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    dismiss()
                    resourceState.data?.let { map ->
                        if (map.containsKey(DefinedParams.message)) {
                            val message = map[DefinedParams.message]
                            if (message is String) {
                                GeneralSuccessDialog.newInstance(
                                    requireContext(),
                                    getString(R.string.clear_red_risk),
                                    message,
                                    needHomeNav = false
                                ) {
                                    callback?.invoke(true)
                                }.show(parentFragmentManager, GeneralSuccessDialog.TAG)
                            }
                        }
                    }
                    viewModel.clearRedRiskResponse.setError()
                }
            }
        }
    }

    private fun initView() {
        binding.btnDone.safeClickListener(this)
        binding.ivClose.safeClickListener(this)
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.btnDone.id -> {
                if (binding.etComments.text.isNullOrBlank())
                    binding.tvErrorMessage.visibility = View.VISIBLE
                else
                    viewModel.clearRedRisk(requireContext(), binding.etComments.text.toString())
            }
            binding.ivClose.id -> {
                dismiss()
            }
        }
    }

    fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }
}