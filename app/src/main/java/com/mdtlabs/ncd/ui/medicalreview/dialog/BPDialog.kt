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
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.AssessmentListRequest
import com.mdtlabs.ncd.data.model.BPResponse
import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.databinding.DialogBloodPressureBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.customviews.DividerNCDItemDecoration
import com.mdtlabs.ncd.ui.medicalreview.AssessmentReadingActivity
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel

class BPDialog: DialogFragment(), View.OnClickListener {

    private lateinit var binding: DialogBloodPressureBinding
    private val viewModel: PatientDetailViewModel by activityViewModels()
    private var patientDetails: PatientDetailsModel? = null

    companion object {
        const val TAG = "BPDialog"
        fun newInstance(): BPDialog {
            return BPDialog()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogBloodPressureBinding.inflate(inflater, container, false)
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

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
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

        viewModel.patientBPLogListResponse.observe(viewLifecycleOwner) { resourceState ->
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
                    resourceState.data?.let { BPLogResponse ->
                        BPLogResponse.data?.let {
                            setAdapter(it)
                        }
                    }
                }
            }
        }
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.ivClose -> {
                viewModel.getPatientDetails()
                dismiss()
            }
            R.id.btnAddNew -> {
                showAddNewBPView()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        patientDetails?.let { patientDetails ->
            SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
                val request = AssessmentListRequest(patientDetails._id, siteEntity.tenantId, false)
                viewModel.getPatientBPLogList(request)
            }
        }
    }

    private fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    private fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }

    private fun setAdapter(listOfBPResponse: ArrayList<BPResponse>) {
        binding.listLayout.rvBPList.layoutManager = LinearLayoutManager(binding.root.context)
        binding.listLayout.rvBPList.addItemDecoration(
            DividerNCDItemDecoration(activity, R.drawable.divider)
        )
        binding.listLayout.rvBPList.adapter = BPAdapter(requireContext(), listOfBPResponse)
    }

    private fun showAddNewBPView() {
        patientDetails?.let {
            val intent = Intent(context, AssessmentReadingActivity::class.java)
            intent.putExtra(IntentConstants.INTENT_FORM_ID, DefinedParams.bp_log)
            intent.putExtra(IntentConstants.IntentPatientDetails, it)
            context?.startActivity(intent)
        }
    }
}