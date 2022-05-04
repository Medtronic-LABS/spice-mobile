package com.medtroniclabs.spice.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.LabTestModel
import com.medtroniclabs.spice.databinding.FragmentLabTestConfirmationDialogBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.LabTestViewModel

class LabTestConfirmationDialog(private val model: LabTestModel) : DialogFragment(), View.OnClickListener {

    private lateinit var binding: FragmentLabTestConfirmationDialogBinding
    private val viewModel: LabTestViewModel by activityViewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let { }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentLabTestConfirmationDialogBinding.inflate(inflater,container,false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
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
        initializeViews()
        setListeners()
    }

    private fun setListeners() {
        binding.btnClose.setOnClickListener(this)
        binding.btnCancel.setOnClickListener(this)
        binding.btnConfirm.setOnClickListener(this)
    }

    private fun initializeViews() {

    }

    companion object {
        const val TAG = "LabTestConfirmationDialog"

        @JvmStatic
        fun newInstance() {

        }
    }

    override fun onClick(mView: View?) {

        when(mView?.id)
        {
            binding.btnClose.id -> dismiss()

            binding.btnCancel.id -> dismiss()

            binding.btnConfirm.id -> {
                val request = HashMap<String, Any>()
                request[DefinedParams.Comment] = model.result_comments ?: ""
                SecuredPreference.getSelectedSiteEntity()?.tenantId?.let {
                    request[DefinedParams.TenantId] = it
                }
                request[DefinedParams.Patient_Track_Id] = viewModel.patientTrackId
                request[DefinedParams.Primary_Id] = model._id ?: ""
                viewModel.reviewLabTestResult(request)
                dismiss()
            }
        }
    }
}