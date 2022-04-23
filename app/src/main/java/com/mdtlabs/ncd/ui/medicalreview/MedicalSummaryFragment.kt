package com.mdtlabs.ncd.ui.medicalreview

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import com.google.android.flexbox.FlexboxLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.custom.signature.view.SignatureView
import com.mdtlabs.ncd.data.model.*
import com.mdtlabs.ncd.databinding.FragmentMedicalSummaryBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.medicalreview.dialog.*
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.MedicalReviewBaseViewModel
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import java.io.File

class MedicalSummaryFragment : BaseFragment(), View.OnClickListener,
    SignatureView.OnSignedListener, PrescriptionDueListener {

    private lateinit var binding: FragmentMedicalSummaryBinding

    private val viewModel: PatientDetailViewModel by activityViewModels()

    private val medicalReviewBaseViewModel: MedicalReviewBaseViewModel by activityViewModels()

    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                getPatientMedicalReviewSummary()
            }
        }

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
                getString(R.string.fp_submit), getString(R.string.fp_submit)
            )
        }
        initView()
        setListeners()
        attachObserver()
    }

    private fun initView() {
        getPatientMedicalReviewSummary()
        setAdapterViews()
    }

    private fun getPatientMedicalReviewSummary() {
        viewModel.patientId?.let { patientId ->
            SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
                viewModel.patientVisitId?.let { visitID ->
                    medicalReviewBaseViewModel.medicalReViewRequest =
                        MedicalReviewBaseRequest(patientId, siteEntity.tenantId, visitID, is_detailed_summary_required = true)
                    medicalReviewBaseViewModel.medicalReViewRequest?.let {
                        viewModel.getPatientMedicalReviewSummary(it)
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
                    if (binding.summaryDetails.btnMedicationPrescribed.visibility == View.VISIBLE) {
                        PrescriptionDueDialog.newInstance(this)
                            .show(childFragmentManager, PrescriptionDueDialog.TAG)
                    } else {
                        uploadSignature()
                    }
                } else {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.sign_error),
                        Toast.LENGTH_SHORT
                    ).show()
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

    private fun loadData(response: SummaryResponse) {
        response.patient_details?.let { patient ->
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
        response.reviewer_details?.let {
            binding.tvClinicianNameDescription.text = "${it.first_name} ${it.last_name}"
        }
        if (response.medical_reviews.size > 0) {
            val model = response.medical_reviews[response.medical_reviews.size - 1]
            renderMedicalReviewDetails(model)
        }
        renderPrescriptionsDetails(response.prescriptions)
        renderSignatureDetails(response.is_signed)
    }

    private fun renderMedicalReviewDetails(medicalReview: MedicalReview) {

        binding.summaryDetails.tvChiefComplaintsDescription.text = getListAsText(medicalReview.complaints)

        binding.summaryDetails.tvClinicalNotesDescription.text =
            requireContext().getString(R.string.hypen_symbol)
        medicalReview.clinical_note?.let {
            if (it.isNotEmpty()) {
                binding.summaryDetails.tvClinicalNotesDescription.text = it
            }
        }

        binding.summaryDetails.tvPhysicalDescription.text = getListAsText(medicalReview.physical_exams)
        if(medicalReview.medical_review_frequency.isNullOrEmpty())
            binding.summaryDetails.nextMedicalReviewHolder.visibility = View.GONE
        else {
            binding.summaryDetails.nextMedicalReviewHolder.visibility = View.VISIBLE
            binding.summaryDetails.tvNextMedicalReviewDesc.text = medicalReview.medical_review_frequency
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

    private fun renderPrescriptionsDetails(prescriptions: ArrayList<SummaryPrescription>) {
        if (prescriptions.isEmpty()) {
            binding.summaryDetails.rvPrescription.visibility = View.GONE
            binding.summaryDetails.btnMedicationPrescribed.visibility = View.VISIBLE
        } else {
            binding.summaryDetails.rvPrescription.visibility = View.VISIBLE
            binding.summaryDetails.btnMedicationPrescribed.visibility = View.GONE
            binding.summaryDetails.rvPrescription.adapter = BulletPointPrescriptionAdapter(prescriptions)
        }
    }

    private fun renderSignatureDetails(isSigned: Boolean) {
        binding.btnClearSign.visibility = View.VISIBLE
        binding.tvSignatureDescription.visibility = View.GONE
        binding.signatureView.visibility = View.VISIBLE
        val filePath = CommonUtils.getFilePath(viewModel.patientVisitId!!, requireContext())
        val signature = "${viewModel.patientVisitId!!}${DefinedParams.SIGN_SUFFIX}.jpeg"
        val file = File(filePath, signature)
        if (file.exists()) {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            binding.signatureView.setSignatureBitmap(bitmap)
        }
    }

    private fun setAdapterViews() {
        val layoutManager = FlexboxLayoutManager(context)
        binding.summaryDetails.rvPrescription.layoutManager = layoutManager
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

    private fun uploadSignature() {
        medicalReviewBaseViewModel.uploadSignature(
            binding.signatureView.getSignatureBitmap(),
            CommonUtils.getFilePath(viewModel.patientVisitId!!, requireContext()),
            medicalReviewBaseViewModel.medicalReViewRequest!!
        )
    }

    /**
     * attach listener to view
     */
    private fun setListeners() {
        binding.btnClearSign.setOnClickListener(this)
        binding.summaryDetails.btnConfirmDiagnosis.setOnClickListener(this)
        binding.signatureView.setOnSignedListener(this)
        binding.summaryDetails.btnMedicationPrescribed.setOnClickListener(this)
        binding.summaryDetails.btnTreatmentPlan.setOnClickListener(this)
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
            R.id.btnMedicationPrescribed -> {
                val intent = Intent(context, PrescriptionCopyActivity::class.java)
                intent.putExtra(IntentConstants.IntentPatientID, viewModel.patientId)
                intent.putExtra(IntentConstants.IntentVisitId, viewModel.patientVisitId)
                intent.putExtra(IntentConstants.isFromSummaryPage, true)
                resultLauncher.launch(intent)
            }
            R.id.btnTreatmentPlan -> {
                TreatmentPlanDialog().show(childFragmentManager, TreatmentPlanDialog.TAG)
            }
        }
    }

    /**
     * OnSignedListener
     */
    override fun onStartSigning() {
        binding.btnClearSign.isEnabled = true
    }

    override fun onSigned() {
        binding.btnClearSign.isEnabled = true
    }

    override fun onClear() {
        binding.btnClearSign.isEnabled = false
    }

    /**
     * PrescriptionDueListener
     */
    override fun submitMedicalReview() {
        uploadSignature()
    }

    companion object
    {
        const val TAG = "MedicalSummaryFragment"
    }
}