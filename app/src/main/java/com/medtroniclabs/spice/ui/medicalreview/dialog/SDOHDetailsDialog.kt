package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.customGetSerializable
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.databinding.DialogSdohDetailsBinding
import com.medtroniclabs.spice.formgeneration.FormGenerator
import com.medtroniclabs.spice.formgeneration.listener.FormEventListener
import com.medtroniclabs.spice.formgeneration.model.FormLayout
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.SDOHViewModel

class SDOHDetailsDialog : DialogFragment(), View.OnClickListener, FormEventListener {

    private lateinit var binding: DialogSdohDetailsBinding

    private val viewModel: SDOHViewModel by activityViewModels()

    private lateinit var formGenerator: FormGenerator

    companion object {
        const val TAG = "SDOHDetailsDialog"
        const val SDOH = "SDOH"

        fun newInstance(sdohDetails: HashMap<String, Any>): SDOHDetailsDialog {
            val args = Bundle()
            val fragment = SDOHDetailsDialog()
            args.putSerializable(SDOH, sdohDetails)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogSdohDetailsBinding.inflate(inflater, container, false)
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false
        initViews()
        setListeners()
    }

    private fun initViews() {
        arguments?.let { args ->
            if (args.containsKey(SDOH))
                viewModel.userValues = args.customGetSerializable(SDOH) as HashMap<String, Any>?
        }
        formGenerator =
            FormGenerator(
                requireContext(),
                binding.llSdoh,
                resultLauncher,
                this,
                binding.nslSdoh,
                SecuredPreference.getIsTranslationEnabled()
            )
        viewModel.fetchWorkFlow()
    }

    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                data?.let { resultIntent ->
                    formGenerator.onSpinnerActivityResult(resultIntent)
                }
            }
        }

    private fun setListeners() {
        binding.labelHeader.ivClose.safeClickListener(this)
        viewModel.formResponseListLiveData.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { entity ->
                        viewModel.userValues?.let { map ->
                            formGenerator.getSDOH(entity, map)
                        }
                    }
                }
            }
        }
    }

    override fun onClick(mView: View?) {
        when (mView?.id) {
            binding.labelHeader.ivClose.id, R.id.btnCancel -> {
                dismiss()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }

    override fun onFormSubmit(resultHashMap: HashMap<String, Any>, serverData: List<FormLayout?>?) {
        /**
         * this method is not used
         */
    }

    override fun onBPInstructionClicked(
        title: String,
        informationList: ArrayList<String>,
        description: String?
    ) {
        /**
         * this method is not used
         */
    }

    override fun onRenderingComplete() {
        /**
         * this method is not used
         */
    }

    override fun loadLocalCache(id: String, localDataCache: Any, selectedParent: Long?) {
        /**
         * this method is not used
         */
    }

    override fun onFormError() {
        /**
         * this method is not used
         */
    }

    override fun onJsonMismatchError() {
        /**
         * this method is not used
         */
    }
}