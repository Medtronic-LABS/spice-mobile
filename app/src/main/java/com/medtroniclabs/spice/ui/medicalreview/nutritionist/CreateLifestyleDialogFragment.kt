package com.medtroniclabs.spice.ui.medicalreview.nutritionist

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.appextensions.markMandatory
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.databinding.FragmentCreateLifestyleDialogBinding
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.TagListCustomView
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.LifeStyleViewModel

class CreateLifestyleDialogFragment() : DialogFragment(), View.OnClickListener {

    private val viewModel: LifeStyleViewModel by activityViewModels()
    private lateinit var binding: FragmentCreateLifestyleDialogBinding
    private lateinit var tagListCustomView: TagListCustomView

    companion object {
        const val TAG = "CreateLifestyleDialogFragment"
        fun newInstance(): CreateLifestyleDialogFragment {
            return CreateLifestyleDialogFragment()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentCreateLifestyleDialogBinding.inflate(inflater, container, false)

        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)

        window?.attributes?.apply {
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            gravity = Gravity.CENTER
        }
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initViews()
        attachObserver()
    }

    override fun onStart() {
        super.onStart()
        val window = dialog?.window
        window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun initViews() {
        binding.tvOtherNotesLbl.markMandatory()
        tagListCustomView = TagListCustomView(requireContext(), binding.chipGroup)

        viewModel.getLifeStyleList()

        binding.labelHeader.ivClose.safeClickListener(this)
        binding.btnCancel.safeClickListener(this)
        binding.btnConfirm.safeClickListener(this)
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            binding.labelHeader.ivClose.id -> {
                dismiss()
            }
            R.id.btnCancel -> {
                dismiss()
            }
            R.id.btnConfirm -> {
                if (activity is BaseActivity) {
                    with(activity as BaseActivity) {
                        logFirebaseEvent(FirebaseEventConstants.mr_lifestyle_submit)
                    }
                }
                createLifestyle()
            }
        }
    }

    private fun attachObserver() {
        viewModel.lifestyleList.observe(this) { list ->
            list?.let {
                tagListCustomView.addChipItemList(list)
            }
        }
    }

    private fun createLifestyle() {
        if (validateInputs()) {
            //api call for create lifestyle
        }
    }

    private fun validateInputs(): Boolean {
        var isValidInput = true
        //input validations
        return isValidInput
    }

    private fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    private fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }
}