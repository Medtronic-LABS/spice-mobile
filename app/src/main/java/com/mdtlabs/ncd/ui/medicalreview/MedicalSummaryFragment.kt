package com.mdtlabs.ncd.ui.medicalreview

import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.custom.signature.view.SignatureView
import com.mdtlabs.ncd.data.model.MedicalReview
import com.mdtlabs.ncd.data.model.MedicalReviewBaseRequest
import com.mdtlabs.ncd.data.model.SummaryResponse
import com.mdtlabs.ncd.databinding.FragmentMedicalSummaryBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.SIGN_DIR
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.medicalreview.dialog.ConfirmDiagnosisDialog
import com.mdtlabs.ncd.ui.medicalreview.dialog.ReviewStatusDialog
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.MedicalReviewBaseViewModel
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import java.io.File

class MedicalSummaryFragment : BaseFragment(), View.OnClickListener,
    SignatureView.OnSignedListener {

    private lateinit var binding: FragmentMedicalSummaryBinding

    private val viewModel: PatientDetailViewModel by activityViewModels()

    private val medicalReviewBaseViewModel: MedicalReviewBaseViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentMedicalSummaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (requireActivity() is MedicalReviewBaseActivity) {
            (requireActivity() as MedicalReviewBaseActivity).changeButtonTextToFinishMedicalReview(
                getString(
                    R.string.fp_submit
                )
            )
        }
        initView()
        setListeners()
        attachObserver()
    }

    private fun initView() {
        viewModel.patientId?.let { patientId ->
            SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
                viewModel.patientVisitId?.let { visitID ->
                    medicalReviewBaseViewModel.medicalReViewRequest =
                        MedicalReviewBaseRequest(patientId, siteEntity.tenantId, visitID)
                    medicalReviewBaseViewModel.medicalReViewRequest?.let {
                        viewModel.getPatientMedicalReviewSummary(
                            it
                        )
                    }

                }
            }
        }
    }

    private fun attachObserver() {
        viewModel.medicalReviewSummaryResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        loadData(it)
                    }
                }
            }
        }
        medicalReviewBaseViewModel.validateValues.observe(viewLifecycleOwner) { statusCode ->
            if (statusCode == 3) {
                if (binding.btnClearSign.isEnabled && medicalReviewBaseViewModel.medicalReViewRequest != null) {
                    medicalReviewBaseViewModel.uploadSignature(
                        binding.signatureView.getSignatureBitmap(),
                        getFilePath(),
                        medicalReviewBaseViewModel.medicalReViewRequest!!
                    )
                }
            }
        }
        medicalReviewBaseViewModel.postSignatureSuccessResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    ReviewStatusDialog.newInstance()
                        .show(childFragmentManager, ReviewStatusDialog.TAG)
                }
            }
        }
    }

    fun getFilePath(): File {
        val cw = ContextWrapper(context)
        val directory = cw.getDir(viewModel.patientId, Context.MODE_PRIVATE)
        return File(directory, SIGN_DIR)
    }

    private fun loadData(response: SummaryResponse) {
        response.patient?.let { patient ->
            if (patient.is_confirm_diagnosis) {
                binding.summaryDetails.tvDiagnosisDescription.text =
                    getListAsText(patient.confirm_diagnosis)
                binding.summaryDetails.btnConfirmDiagnosis.visibility = View.INVISIBLE
            } else {
                binding.summaryDetails.btnConfirmDiagnosis.visibility = View.VISIBLE
                binding.summaryDetails.tvDiagnosisDescription.text =
                    getListAsText(patient.provisional_diagnosis)
            }
        }
        response.reviewerDetails?.let {
            binding.tvClinicianNameDescription.text = "${it.first_name} ${it.last_name} "
        }
        response.medicalReview?.let {
            renderMedicalReviewDetails(it)
        }
        renderSignatureDetails(response.is_signed)
    }

    private fun renderMedicalReviewDetails(medicalReview: MedicalReview) {

        binding.summaryDetails.tvChiefComplaintsDescription.text =
            requireContext().getString(R.string.hypen_symbol)
        val complaints = getListAsText(medicalReview.complaints)
        if (complaints == requireContext().getString(R.string.hypen_symbol)) {
            medicalReview.complaint_comments?.let {
                binding.summaryDetails.tvChiefComplaintsDescription.text = it
            }
        } else {
            binding.summaryDetails.tvChiefComplaintsDescription.text = complaints
        }

        binding.summaryDetails.tvClinicalNotesDescription.text =
            requireContext().getString(R.string.hypen_symbol)
        medicalReview.clinical_note?.let {
            if (it.isNotEmpty()) {
                binding.summaryDetails.tvClinicalNotesDescription.text = it
            }
        }

        binding.summaryDetails.tvPhysicalDescription.text =
            requireContext().getString(R.string.hypen_symbol)
        val physicalExam = getListAsText(medicalReview.physical_exams)
        if (physicalExam == requireContext().getString(R.string.hypen_symbol)) {
            medicalReview.physical_exam_comments?.let {
                binding.summaryDetails.tvPhysicalDescription.text = it
            }
        } else {
            binding.summaryDetails.tvPhysicalDescription.text = physicalExam
        }
        binding.tvDateOfReviewDescription.text = requireContext().getString(R.string.hypen_symbol)
        medicalReview.reviewed_at?.let {
            if (it.isNotEmpty()) {
                binding.tvDateOfReviewDescription.text = DateUtils.convertDateTimeToDate(
                    it,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                )
            }
        }
        medicalReviewBaseViewModel.medicalReViewRequest?.let { request ->
            request.medical_review_id = medicalReview._id
        }
    }

    private fun renderSignatureDetails(isSigned: Boolean) {
        if (isSigned) {
            binding.tvSignatureDescription.visibility = View.VISIBLE
            binding.signatureView.visibility = View.GONE
            binding.btnClearSign.visibility = View.GONE
        } else {
            binding.btnClearSign.visibility = View.VISIBLE
            binding.tvSignatureDescription.visibility = View.GONE
            binding.signatureView.visibility = View.VISIBLE
        }
    }

    private fun getListAsText(list: ArrayList<String>?): String {
        val resultStringBuilder = StringBuilder()
        list?.let { list ->
            if (list.isNotEmpty()) {
                list.forEachIndexed { index, generalModel ->
                    resultStringBuilder.append(generalModel)
                    if (index != list.size - 1) {
                        resultStringBuilder.append(getString(R.string.comma_symbol))
                    }
                }
            } else {
                resultStringBuilder.append(getString(R.string.hypen_symbol))
            }
        }
        return resultStringBuilder.toString()
    }

    /**
     * attach listener to view
     */
    private fun setListeners() {
        binding.btnClearSign.setOnClickListener(this)
        binding.summaryDetails.btnConfirmDiagnosis.setOnClickListener(this)
        binding.signatureView.setOnSignedListener(this)
    }

    /**
     * listener for view on click events
     * @param view respected view clicked
     */
    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnClearSign -> {
                binding.signatureView.clear()
            }
            R.id.btnConfirmDiagnosis -> {
                ConfirmDiagnosisDialog.newInstance(true)
                    .show(childFragmentManager, ConfirmDiagnosisDialog.TAG)
            }
        }
    }

    override fun onStartSigning() {
        binding.btnClearSign.isEnabled = true
    }

    override fun onSigned() {
        binding.btnClearSign.isEnabled = true
    }

    override fun onClear() {
        binding.btnClearSign.isEnabled = false
    }
}