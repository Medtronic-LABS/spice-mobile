package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.data.model.AssessmentListRequest
import com.mdtlabs.ncd.data.model.BloodGlucose
import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.databinding.DialogBloodGlucoseBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.customviews.DividerNCDItemDecoration
import com.mdtlabs.ncd.ui.medicalreview.AssessmentReadingActivity
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel

class BloodGlucoseDialog: DialogFragment(), View.OnClickListener {

    private lateinit var binding: DialogBloodGlucoseBinding
    private val viewModel: PatientDetailViewModel by activityViewModels()
    private var patientDetails: PatientDetailsModel? = null

    companion object {
        const val TAG = "BloodGlucoseDialog"
        fun newInstance(): BloodGlucoseDialog {
            return BloodGlucoseDialog()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogBloodGlucoseBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false
        initializeView()
        attachListeners()
    }

    override fun onResume() {
        super.onResume()
        patientDetails?.let { patientDetails ->
            val request = AssessmentListRequest(patientDetails._id, null, false)
            viewModel.getPatientBloodGlucoseList(request)
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.ivClose -> {
                viewModel.getPatientDetails()
                dismiss()
            }
            R.id.btnAddNew -> {
                showGlucoseView()
            }
        }
    }

    private fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    private fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }

    private fun initializeView() {
        binding.ivClose.setOnClickListener(this)
        binding.listLayout.btnAddNew.setOnClickListener(this)
    }


    private fun attachListeners() {

        viewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    resourceState.data?.let {
                        patientDetails = it
                    }
                }
            }
        }

        viewModel.patientBloodGlucoseListResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    Toast.makeText(requireContext(), "Some error occurred", Toast.LENGTH_SHORT)
                        .show()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { BloodGlucose ->
                        BloodGlucose.data?.let {
                            setAdapter(it)
                        }
                    }
                }
            }
        }
    }

    private fun setAdapter(bloodGlucoseList: ArrayList<BloodGlucose>) {
        binding.listLayout.rvBloodGlucose.layoutManager = LinearLayoutManager(binding.root.context)
        binding.listLayout.rvBloodGlucose.addItemDecoration(
            DividerNCDItemDecoration(activity, R.drawable.divider)
        )
        binding.listLayout.rvBloodGlucose.adapter = BloodGlucoseAdapter(requireContext(), bloodGlucoseList)
    }

    private fun showGlucoseView() {
        patientDetails?.let {
            val intent = Intent(context, AssessmentReadingActivity::class.java)
            intent.putExtra(IntentConstants.INTENT_FORM_ID, DefinedParams.glucose_log)
            intent.putExtra(IntentConstants.IntentPatientDetails, it)
            context?.startActivity(intent)
        }
    }

}